package com.masai.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.dto.AffectedPassenger;
import com.masai.dto.SeatMap;
import com.masai.dto.TripAssignmentRequest;
import com.masai.dto.TripAtRisk;
import com.masai.dto.TripCancelRequest;
import com.masai.dto.TripDelayRequest;
import com.masai.dto.TripDisruptionResponse;
import com.masai.dto.TripRequest;
import com.masai.event.TripDisruptionEvent;
import com.masai.exception.ScheduleConflictException;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.model.Driver;
import com.masai.model.Route;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.repository.BusDao;
import com.masai.repository.DriverRepo;
import com.masai.repository.RouteRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional
public class TripServiceImpl implements TripService {

	private final TripRepo tripRepo;
	private final RouteRepo routeRepo;
	private final BusDao busDao;
	private final DriverRepo driverRepo;
	private final TripAssignmentValidator assignmentValidator;
	private final SeatLayoutService seatLayoutService;
	private final TripPassengerProvider passengerProvider;
	private final ApplicationEventPublisher eventPublisher;
	private final AccessGuard accessGuard;
	private final Clock clock;

	public TripServiceImpl(TripRepo tripRepo, RouteRepo routeRepo, BusDao busDao, DriverRepo driverRepo,
			TripAssignmentValidator assignmentValidator, SeatLayoutService seatLayoutService,
			TripPassengerProvider passengerProvider, ApplicationEventPublisher eventPublisher,
			AccessGuard accessGuard, Clock clock) {
		this.tripRepo = tripRepo;
		this.routeRepo = routeRepo;
		this.busDao = busDao;
		this.driverRepo = driverRepo;
		this.assignmentValidator = assignmentValidator;
		this.seatLayoutService = seatLayoutService;
		this.passengerProvider = passengerProvider;
		this.eventPublisher = eventPublisher;
		this.accessGuard = accessGuard;
		this.clock = clock;
	}

	// ---------------- scheduling ----------------

	@Override
	public Trip scheduleTrip(TripRequest request, String key)
			throws SchedulingException, ScheduleConflictException, UserException {
		accessGuard.requireStaff(key, "schedule trips");

		Route route = findRoute(request.routeId());
		Bus bus = findBus(request.busId());
		Driver driver = findDriver(request.driverId());
		LocalDateTime departure = request.departureTime();
		LocalDateTime arrival = arrivalFor(route, departure, request.arrivalTime());

		if (!departure.isAfter(LocalDateTime.now(clock))) {
			throw new SchedulingException("Departure time " + departure + " is in the past");
		}
		requireSeats(bus);
		assignmentValidator.check(bus, driver, departure, arrival, null);

		return tripRepo.save(Trip.schedule(route, bus, driver, departure, arrival, null));
	}

	/** Arrival = given arrival, or departure + the route's estimated travel time. */
	static LocalDateTime arrivalFor(Route route, LocalDateTime departure, LocalDateTime arrival)
			throws SchedulingException {
		if (arrival != null) {
			if (!arrival.isAfter(departure)) {
				throw new SchedulingException("Arrival time must be after departure time");
			}
			return arrival;
		}
		if (route.getDurationMinutes() == null || route.getDurationMinutes() <= 0) {
			throw new SchedulingException("Route " + route.getRouteId()
					+ " has no durationMinutes; give arrivalTime or set the route's travel time");
		}
		return departure.plusMinutes(route.getDurationMinutes());
	}

	static void requireSeats(Bus bus) throws SchedulingException {
		if (bus.getSeats() == null || bus.getSeats() <= 0) {
			throw new SchedulingException("Bus " + bus.getPlateNumber()
					+ " has no seat count; assign a seat layout first");
		}
	}

	// ---------------- queries ----------------

	@Override
	@Transactional(readOnly = true)
	public Trip viewTrip(Integer tripId, String key) throws SchedulingException, UserException {
		accessGuard.requireLogin(key, "view trips");
		return findTrip(tripId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Trip> viewTrips(LocalDate date, Integer routeId, TripStatus status, String key)
			throws UserException {
		accessGuard.requireStaff(key, "view all trips");
		List<Trip> trips = date != null
				? tripRepo.findByServiceDateAndStatusInOrderByDepartureTime(date, EnumSet.allOf(TripStatus.class))
				: tripRepo.findAllByOrderByDepartureTimeDesc();
		return trips.stream()
				.filter(t -> routeId == null || routeId.equals(t.getRoute().getRouteId()))
				.filter(t -> status == null || status == t.getStatus())
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Trip> searchTrips(String from, String to, LocalDate date, String key)
			throws SchedulingException, UserException {
		accessGuard.requireLogin(key, "search trips");
		if (from == null || from.isBlank() || to == null || to.isBlank()) {
			throw new SchedulingException("Both 'from' and 'to' are required");
		}
		LocalDateTime now = LocalDateTime.now(clock);
		return tripRepo.findByServiceDateAndStatusInOrderByDepartureTime(date, TripStatus.UPCOMING).stream()
				.filter(t -> t.getDepartureTime().isAfter(now))
				.filter(t -> t.getRoute().serves(from, to))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public SeatMap tripSeatMap(Integer tripId, String key) throws SchedulingException, UserException {
		accessGuard.requireLogin(key, "view seat maps");
		Trip trip = findTrip(tripId);
		if (trip.getBus().getSeatLayout() == null) {
			throw new SchedulingException("Bus " + trip.getBus().getPlateNumber() + " has no seat layout assigned");
		}
		return seatLayoutService.buildSeatMap(trip.getBus().getSeatLayout());
	}

	@Override
	@Transactional(readOnly = true)
	public List<TripAtRisk> tripsAtRisk(Integer days, String key) throws UserException {
		accessGuard.requireStaff(key, "view trips at risk");
		LocalDateTime now = LocalDateTime.now(clock);
		int window = days != null && days > 0 ? days : 7;
		List<TripAtRisk> atRisk = new ArrayList<>();
		for (Trip t : tripRepo.findByStatusInAndDepartureTimeBetweenOrderByDepartureTime(TripStatus.UPCOMING, now,
				now.plusDays(window))) {
			List<String> problems = assignmentValidator.problems(t.getBus(), t.getDriver(), t.getDepartureTime(),
					t.getArrivalTime(), t.getTripId());
			if (!problems.isEmpty()) {
				atRisk.add(FleetComplianceServiceImpl.toTripAtRisk(t, problems));
			}
		}
		return atRisk;
	}

	// ---------------- operations ----------------

	@Override
	public Trip reassignTrip(Integer tripId, TripAssignmentRequest request, String key)
			throws SchedulingException, ScheduleConflictException, UserException {
		accessGuard.requireStaff(key, "reassign trips");
		Trip trip = findTrip(tripId);
		requireUpcoming(trip, "reassigned");
		if (request.busId() == null && request.driverId() == null) {
			throw new SchedulingException("Give a busId and/or a driverId to reassign");
		}

		Bus bus = request.busId() != null ? findBus(request.busId()) : trip.getBus();
		Driver driver = request.driverId() != null ? findDriver(request.driverId()) : trip.getDriver();
		requireSeats(bus);

		int booked = trip.getBookedSeats();
		if (bus.getSeats() < booked) {
			throw new SchedulingException("Bus " + bus.getPlateNumber() + " has only " + bus.getSeats()
					+ " seats but " + booked + " seats are already booked on trip " + tripId);
		}
		assignmentValidator.check(bus, driver, trip.getDepartureTime(), trip.getArrivalTime(), tripId);

		trip.setBus(bus);
		trip.setDriver(driver);
		trip.setTotalSeats(bus.getSeats());
		trip.setAvailableSeats(bus.getSeats() - booked);
		return tripRepo.save(trip);
	}

	@Override
	public TripDisruptionResponse delayTrip(Integer tripId, TripDelayRequest request, String key)
			throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "delay trips");
		Trip trip = findTrip(tripId);
		requireUpcoming(trip, "delayed");

		int minutes = request.minutes();
		trip.setDepartureTime(trip.getDepartureTime().plusMinutes(minutes));
		trip.setArrivalTime(trip.getArrivalTime().plusMinutes(minutes));
		trip.setDelayMinutes((trip.getDelayMinutes() == null ? 0 : trip.getDelayMinutes()) + minutes);
		trip.setStatus(TripStatus.DELAYED);
		trip.setStatusReason(request.reason().trim());
		Trip saved = tripRepo.save(trip);

		return notifyPassengers(saved, TripDisruptionEvent.Type.DELAYED);
	}

	@Override
	public TripDisruptionResponse cancelTrip(Integer tripId, TripCancelRequest request, String key)
			throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "cancel trips");
		Trip trip = findTrip(tripId);
		requireUpcoming(trip, "cancelled");

		trip.setStatus(TripStatus.CANCELLED);
		trip.setStatusReason(request.reason().trim());
		Trip saved = tripRepo.save(trip);

		return notifyPassengers(saved, TripDisruptionEvent.Type.CANCELLED);
	}

	/**
	 * Publishes the event for Module 5. Listeners run after the transaction commits,
	 * so nobody is notified about a change that was rolled back.
	 */
	private TripDisruptionResponse notifyPassengers(Trip trip, TripDisruptionEvent.Type type) {
		List<AffectedPassenger> passengers = passengerProvider.passengersOf(trip);
		eventPublisher.publishEvent(new TripDisruptionEvent(type, trip.getTripId(), trip.getRoute().getRouteFrom(),
				trip.getRoute().getRouteTo(), trip.getBus().getPlateNumber(), trip.getScheduledDepartureTime(),
				trip.getDepartureTime(), trip.getDelayMinutes() == null ? 0 : trip.getDelayMinutes(),
				trip.getStatusReason(), passengers, LocalDateTime.now(clock)));
		return new TripDisruptionResponse(trip, passengers.size(), passengers);
	}

	@Override
	public Trip markDeparted(Integer tripId, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "update trip status");
		Trip trip = findTrip(tripId);
		requireUpcoming(trip, "marked as departed");
		trip.setStatus(TripStatus.DEPARTED);
		return tripRepo.save(trip);
	}

	@Override
	public Trip markCompleted(Integer tripId, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "update trip status");
		Trip trip = findTrip(tripId);
		if (trip.getStatus() != TripStatus.DEPARTED) {
			throw new SchedulingException("Trip " + tripId + " is " + trip.getStatus()
					+ "; only a DEPARTED trip can be completed");
		}
		trip.setStatus(TripStatus.COMPLETED);
		return tripRepo.save(trip);
	}

	// ---------------- helpers ----------------

	private static void requireUpcoming(Trip trip, String action) throws SchedulingException {
		if (!trip.getStatus().isUpcoming()) {
			throw new SchedulingException("Trip " + trip.getTripId() + " is " + trip.getStatus()
					+ " and cannot be " + action);
		}
	}

	private Trip findTrip(Integer tripId) throws SchedulingException {
		return tripRepo.findById(tripId)
				.orElseThrow(() -> new SchedulingException("Trip with id " + tripId + " does not exist"));
	}

	private Route findRoute(Integer routeId) throws SchedulingException {
		return routeRepo.findById(routeId)
				.orElseThrow(() -> new SchedulingException("Route with id " + routeId + " does not exist"));
	}

	private Bus findBus(Integer busId) throws SchedulingException {
		return busDao.findById(busId)
				.orElseThrow(() -> new SchedulingException("Bus with id " + busId + " does not exist"));
	}

	private Driver findDriver(Integer driverId) throws SchedulingException {
		return driverRepo.findById(driverId)
				.orElseThrow(() -> new SchedulingException("Driver with id " + driverId + " does not exist"));
	}
}

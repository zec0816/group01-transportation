package com.masai.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.exception.BusException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.model.BusStatus;
import com.masai.model.Route;
import com.masai.model.SeatLayout;
import com.masai.model.TripStatus;
import com.masai.repository.BusDao;
import com.masai.repository.MaintenanceRecordRepo;
import com.masai.repository.RouteRepo;
import com.masai.repository.SeatLayoutRepo;
import com.masai.repository.TimetableRepo;
import com.masai.repository.TripRepo;

/**
 * Module 2 (modified) - fleet management. A bus is a vehicle; routes and times now
 * live on Trip. The base app's route link (routeFrom/routeTo) is still accepted so
 * the existing reservation flow keeps working.
 */
@Service
@Transactional
public class BusServiceImpl implements BusService {

	/** Malaysian plate after removing spaces, e.g. WXY1234, PKN88, VAA1234A. */
	private static final String PLATE_PATTERN = "^[A-Z]{1,3}\\d{1,4}[A-Z]?$";

	private final BusDao busdao;
	private final RouteRepo rrepo;
	private final SeatLayoutRepo seatLayoutRepo;
	private final TripRepo tripRepo;
	private final TimetableRepo timetableRepo;
	private final MaintenanceRecordRepo maintenanceRepo;
	private final TripAssignmentValidator assignmentValidator;
	private final AccessGuard accessGuard;
	private final Clock clock;

	public BusServiceImpl(BusDao busdao, RouteRepo rrepo, SeatLayoutRepo seatLayoutRepo, TripRepo tripRepo,
			TimetableRepo timetableRepo, MaintenanceRecordRepo maintenanceRepo,
			TripAssignmentValidator assignmentValidator, AccessGuard accessGuard, Clock clock) {
		this.busdao = busdao;
		this.rrepo = rrepo;
		this.seatLayoutRepo = seatLayoutRepo;
		this.tripRepo = tripRepo;
		this.timetableRepo = timetableRepo;
		this.maintenanceRepo = maintenanceRepo;
		this.assignmentValidator = assignmentValidator;
		this.accessGuard = accessGuard;
		this.clock = clock;
	}

	@Override
	public Bus addBus(Bus bus, String key) throws BusException, UserException {
		accessGuard.requireStaff(key, "add bus");

		bus.setBusId(null);
		bus.setPlateNumber(normalisePlate(bus.getPlateNumber()));
		if (busdao.findByPlateNumber(bus.getPlateNumber()).isPresent()) {
			throw new BusException("Bus with plate number " + bus.getPlateNumber() + " already exists");
		}

		SeatLayout layout = resolveLayout(bus);
		if (layout != null) {
			bus.setSeatLayout(layout);
			bus.setSeats(layout.getTotalSeats());
		} else if (bus.getSeats() == null || bus.getSeats() <= 0) {
			throw new BusException("Give a seatLayoutId or a positive number of seats");
		}
		if (bus.getAvailableSeats() == null) {
			bus.setAvailableSeats(bus.getSeats());
		}
		if (bus.getStatus() == null) {
			bus.setStatus(BusStatus.ACTIVE);
		}

		// legacy (base app): a bus given routeFrom/routeTo is linked to that route
		if (bus.getRouteFrom() != null || bus.getRouteTo() != null) {
			Route route = rrepo.findByRouteFromAndRouteTo(bus.getRouteFrom(), bus.getRouteTo());
			if (route == null) {
				throw new BusException("Cannot find route for adding Bus");
			}
			bus.setRoute(route);
			route.getBuslist().add(bus);
		}
		return busdao.save(bus);
	}

	@Override
	public Bus updateBus(Bus bus, String key) throws BusException, UserException {
		accessGuard.requireStaff(key, "update bus");
		if (bus.getBusId() == null) {
			throw new BusException("busId is mandatory to update a Bus");
		}
		Bus curr = find(bus.getBusId());
		boolean hasUpcomingTrips = hasUpcomingTrips(curr.getBusId());

		// legacy rule (base app): a bus with seats booked through the old reservation flow is locked
		if (curr.getAvailableSeats() != null && !Objects.equals(curr.getAvailableSeats(), curr.getSeats())) {
			throw new BusException("Cannot update Bus already scheduled");
		}

		if (bus.getPlateNumber() != null) {
			String plate = normalisePlate(bus.getPlateNumber());
			boolean takenByOther = busdao.findByPlateNumber(plate)
					.filter(other -> !other.getBusId().equals(curr.getBusId())).isPresent();
			if (takenByOther) {
				throw new BusException("Bus with plate number " + plate + " already exists");
			}
			curr.setPlateNumber(plate);
		}

		SeatLayout layout = resolveLayout(bus);
		boolean seatsChange = layout != null || (bus.getSeats() != null && !bus.getSeats().equals(curr.getSeats()));
		if (seatsChange && hasUpcomingTrips) {
			throw new BusException("Cannot change the seats of bus " + curr.getPlateNumber()
					+ ": it has upcoming trips. Reassign those trips first");
		}
		if (layout != null) {
			applySeats(curr, layout, layout.getTotalSeats());
		} else if (bus.getSeats() != null) {
			if (bus.getSeats() <= 0) {
				throw new BusException("seats must be greater than 0");
			}
			applySeats(curr, null, bus.getSeats());
		}

		if (bus.getStatus() == BusStatus.RETIRED && hasUpcomingTrips) {
			throw new BusException("Cannot retire bus " + curr.getPlateNumber()
					+ ": it has upcoming trips. Reassign those trips first");
		}

		// legacy route link
		if (bus.getRouteFrom() != null && bus.getRouteTo() != null) {
			Route route = rrepo.findByRouteFromAndRouteTo(bus.getRouteFrom(), bus.getRouteTo());
			if (route == null) {
				throw new BusException("Invalid route details");
			}
			if (curr.getRoute() != null) {
				curr.getRoute().getBuslist().remove(curr);
			}
			curr.setRoute(route);
			route.getBuslist().add(curr);
			curr.setRouteFrom(bus.getRouteFrom());
			curr.setRouteTo(bus.getRouteTo());
		}

		if (bus.getBusName() != null) curr.setBusName(bus.getBusName());
		if (bus.getBusType() != null) curr.setBusType(bus.getBusType());
		if (bus.getStatus() != null) curr.setStatus(bus.getStatus());
		if (bus.getDriverName() != null) curr.setDriverName(bus.getDriverName());
		if (bus.getArrivalTime() != null) curr.setArrivalTime(bus.getArrivalTime());
		if (bus.getDepartureTime() != null) curr.setDepartureTime(bus.getDepartureTime());
		if (bus.getRoadTaxExpiry() != null) curr.setRoadTaxExpiry(bus.getRoadTaxExpiry());
		if (bus.getPermitExpiry() != null) curr.setPermitExpiry(bus.getPermitExpiry());
		if (bus.getLastServiceDate() != null) curr.setLastServiceDate(bus.getLastServiceDate());
		if (bus.getNextServiceDue() != null) curr.setNextServiceDue(bus.getNextServiceDue());

		return busdao.save(curr);
	}

	@Override
	public Bus deleteBus(Integer busId, String key) throws BusException, UserException {
		accessGuard.requireStaff(key, "delete Bus");
		Bus exbus = find(busId);

		if (exbus.getAvailableSeats() != null && !Objects.equals(exbus.getAvailableSeats(), exbus.getSeats())) {
			throw new BusException("Cannot delete Bus already scheduled");
		}
		if (tripRepo.existsByBus_BusId(busId) || timetableRepo.existsByBus_BusId(busId)) {
			throw new BusException("Cannot delete bus " + exbus.getPlateNumber()
					+ ": it has trips or timetables on record. Set status to RETIRED instead");
		}
		maintenanceRepo.deleteByBus_BusId(busId);
		if (exbus.getRoute() != null) {
			exbus.getRoute().getBuslist().remove(exbus);
		}
		busdao.delete(exbus);
		return exbus;
	}

	@Override
	@Transactional(readOnly = true)
	public Bus viewBus(Integer busId, String key) throws BusException, UserException {
		accessGuard.requireLogin(key, "view bus");
		return find(busId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Bus> viewBusByType(String busType, String key) throws BusException, UserException {
		accessGuard.requireLogin(key, "view buses");
		List<Bus> bList = busdao.findByBusType(busType);
		if (bList.isEmpty()) {
			throw new BusException("bus list is empty");
		}
		return bList;
	}

	@Override
	@Transactional(readOnly = true)
	public List<Bus> viewAllBus(String key) throws BusException, UserException {
		accessGuard.requireLogin(key, "view buses");
		List<Bus> buslist = busdao.findAll();
		if (buslist.isEmpty()) {
			throw new BusException("bus list is empty");
		}
		return buslist;
	}

	// ---------------- Module 2 ----------------

	@Override
	public Bus assignSeatLayout(Integer busId, Integer layoutId, String key) throws BusException, UserException {
		accessGuard.requireStaff(key, "assign seat layouts");
		Bus bus = find(busId);
		SeatLayout layout = seatLayoutRepo.findById(layoutId)
				.orElseThrow(() -> new BusException("Seat layout with id " + layoutId + " does not exist"));
		if (hasUpcomingTrips(busId)) {
			throw new BusException("Cannot change the seat layout of bus " + bus.getPlateNumber()
					+ ": it has upcoming trips. Reassign those trips first");
		}
		applySeats(bus, layout, layout.getTotalSeats());
		return busdao.save(bus);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Bus> availableBuses(LocalDateTime from, LocalDateTime to, String key)
			throws BusException, UserException {
		accessGuard.requireStaff(key, "view bus availability");
		if (from == null || to == null || !to.isAfter(from)) {
			throw new BusException("'from' and 'to' are required and 'to' must be after 'from'");
		}
		return busdao.findAll().stream()
				.filter(b -> b.getStatus() == BusStatus.ACTIVE)
				.filter(b -> assignmentValidator.busProblems(b, from, to, null).isEmpty())
				.toList();
	}

	// ---------------- helpers ----------------

	/** Sets the seat count; the legacy availableSeats follows it while no legacy booking exists. */
	private static void applySeats(Bus bus, SeatLayout layout, int seats) {
		boolean noLegacyBookings = bus.getAvailableSeats() == null
				|| Objects.equals(bus.getAvailableSeats(), bus.getSeats());
		bus.setSeatLayout(layout);
		bus.setSeats(seats);
		if (noLegacyBookings) {
			bus.setAvailableSeats(seats);
		}
	}

	/** Accepts either "seatLayoutId": 1 or "seatLayout": {"layoutId": 1} in the request body. */
	private SeatLayout resolveLayout(Bus bus) throws BusException {
		Integer layoutId = bus.getSeatLayoutId() != null ? bus.getSeatLayoutId()
				: bus.getSeatLayout() != null ? bus.getSeatLayout().getLayoutId() : null;
		if (layoutId == null) {
			return null;
		}
		return seatLayoutRepo.findById(layoutId)
				.orElseThrow(() -> new BusException("Seat layout with id " + layoutId + " does not exist"));
	}

	private boolean hasUpcomingTrips(Integer busId) {
		return !tripRepo.findByBus_BusIdAndStatusInAndDepartureTimeAfterOrderByDepartureTime(busId,
				TripStatus.UPCOMING, LocalDateTime.now(clock)).isEmpty();
	}

	static String normalisePlate(String plate) throws BusException {
		if (plate == null || plate.isBlank()) {
			throw new BusException("plateNumber is mandatory");
		}
		String normalised = plate.replaceAll("[\\s-]+", "").toUpperCase();
		if (!normalised.matches(PLATE_PATTERN)) {
			throw new BusException("plateNumber '" + plate + "' is not a valid Malaysian plate, e.g. WXY 1234");
		}
		return normalised;
	}

	private Bus find(Integer busId) throws BusException {
		return busdao.findById(busId).orElseThrow(() -> new BusException("Bus doesn't exists with this " + busId + " id"));
	}
}

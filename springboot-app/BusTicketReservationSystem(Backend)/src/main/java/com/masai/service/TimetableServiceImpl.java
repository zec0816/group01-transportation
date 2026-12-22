package com.masai.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.config.SchedulingProperties;
import com.masai.dto.GenerationResult;
import com.masai.dto.GenerationResult.CreatedTrip;
import com.masai.dto.GenerationResult.SkippedDate;
import com.masai.dto.TimetableRequest;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.model.Driver;
import com.masai.model.Route;
import com.masai.model.Timetable;
import com.masai.model.Trip;
import com.masai.repository.BusDao;
import com.masai.repository.DriverRepo;
import com.masai.repository.RouteRepo;
import com.masai.repository.TimetableRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional
public class TimetableServiceImpl implements TimetableService {

	private final TimetableRepo timetableRepo;
	private final TripRepo tripRepo;
	private final RouteRepo routeRepo;
	private final BusDao busDao;
	private final DriverRepo driverRepo;
	private final TripAssignmentValidator assignmentValidator;
	private final AccessGuard accessGuard;
	private final SchedulingProperties properties;
	private final Clock clock;

	public TimetableServiceImpl(TimetableRepo timetableRepo, TripRepo tripRepo, RouteRepo routeRepo, BusDao busDao,
			DriverRepo driverRepo, TripAssignmentValidator assignmentValidator, AccessGuard accessGuard,
			SchedulingProperties properties, Clock clock) {
		this.timetableRepo = timetableRepo;
		this.tripRepo = tripRepo;
		this.routeRepo = routeRepo;
		this.busDao = busDao;
		this.driverRepo = driverRepo;
		this.assignmentValidator = assignmentValidator;
		this.accessGuard = accessGuard;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public Timetable createTimetable(TimetableRequest request, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "create timetables");
		if (request.validTo().isBefore(request.validFrom())) {
			throw new SchedulingException("validTo cannot be before validFrom");
		}
		Route route = routeRepo.findById(request.routeId())
				.orElseThrow(() -> new SchedulingException("Route with id " + request.routeId() + " does not exist"));
		if (route.getDurationMinutes() == null || route.getDurationMinutes() <= 0) {
			throw new SchedulingException("Route " + route.getRouteId()
					+ " needs durationMinutes before it can have a timetable");
		}
		Bus bus = busDao.findById(request.busId())
				.orElseThrow(() -> new SchedulingException("Bus with id " + request.busId() + " does not exist"));
		TripServiceImpl.requireSeats(bus);
		Driver driver = driverRepo.findById(request.driverId())
				.orElseThrow(() -> new SchedulingException("Driver with id " + request.driverId() + " does not exist"));

		Timetable timetable = new Timetable();
		timetable.setRoute(route);
		timetable.setBus(bus);
		timetable.setDriver(driver);
		timetable.setDepartureTime(request.departureTime());
		timetable.setOperatingDays(EnumSet.copyOf(request.operatingDays()));
		timetable.setValidFrom(request.validFrom());
		timetable.setValidTo(request.validTo());
		timetable.setActive(true);
		return timetableRepo.save(timetable);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Timetable> viewAllTimetables(String key) throws UserException {
		accessGuard.requireStaff(key, "view timetables");
		return timetableRepo.findAll();
	}

	@Override
	@Transactional(readOnly = true)
	public Timetable viewTimetable(Integer timetableId, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "view timetables");
		return find(timetableId);
	}

	@Override
	public Timetable deactivateTimetable(Integer timetableId, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "deactivate timetables");
		Timetable timetable = find(timetableId);
		timetable.setActive(false);
		return timetableRepo.save(timetable);
	}

	@Override
	public Timetable deleteTimetable(Integer timetableId, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "delete timetables");
		Timetable timetable = find(timetableId);
		if (tripRepo.existsByTimetable_TimetableId(timetableId)) {
			throw new SchedulingException("Timetable " + timetableId
					+ " already generated trips; deactivate it instead of deleting");
		}
		timetableRepo.delete(timetable);
		return timetable;
	}

	@Override
	public GenerationResult generateTrips(Integer timetableId, LocalDate from, LocalDate to, String key)
			throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "generate trips");
		Timetable timetable = find(timetableId);
		if (!timetable.isActive()) {
			throw new SchedulingException("Timetable " + timetableId + " is inactive");
		}

		LocalDate today = LocalDate.now(clock);
		LocalDate start = from != null ? from : max(timetable.getValidFrom(), today);
		LocalDate end = to != null ? to
				: min(timetable.getValidTo(), start.plusDays(properties.getMaxGenerationDays() - 1L));
		if (end.isBefore(start)) {
			throw new SchedulingException("Nothing to generate: 'to' (" + end + ") is before 'from' (" + start + ")");
		}
		long span = ChronoUnit.DAYS.between(start, end) + 1;
		if (span > properties.getMaxGenerationDays()) {
			throw new SchedulingException("Cannot generate " + span + " days at once; the limit is "
					+ properties.getMaxGenerationDays() + " days");
		}

		Route route = timetable.getRoute();
		LocalDateTime now = LocalDateTime.now(clock);
		List<CreatedTrip> created = new ArrayList<>();
		List<SkippedDate> skipped = new ArrayList<>();

		for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
			if (!timetable.runsOn(date)) {
				continue; // not an operating day or outside validity: nothing expected, nothing to report
			}
			LocalDateTime departure = LocalDateTime.of(date, timetable.getDepartureTime());
			LocalDateTime arrival = departure.plusMinutes(route.getDurationMinutes());

			if (tripRepo.existsByTimetable_TimetableIdAndServiceDate(timetableId, date)) {
				skipped.add(new SkippedDate(date, List.of("Trip already generated for this date")));
				continue;
			}
			if (!departure.isAfter(now)) {
				skipped.add(new SkippedDate(date, List.of("Departure time has already passed")));
				continue;
			}
			List<String> problems = assignmentValidator.problems(timetable.getBus(), timetable.getDriver(),
					departure, arrival, null);
			if (!problems.isEmpty()) {
				skipped.add(new SkippedDate(date, problems));
				continue;
			}
			// saved immediately so the next dates are clash-checked against it too
			Trip trip = tripRepo.save(Trip.schedule(route, timetable.getBus(), timetable.getDriver(), departure,
					arrival, timetable));
			created.add(new CreatedTrip(trip.getTripId(), departure, arrival));
		}
		return new GenerationResult(timetableId, start, end, created.size(), skipped.size(), created, skipped);
	}

	private Timetable find(Integer timetableId) throws SchedulingException {
		return timetableRepo.findById(timetableId)
				.orElseThrow(() -> new SchedulingException("Timetable with id " + timetableId + " does not exist"));
	}

	private static LocalDate max(LocalDate a, LocalDate b) {
		return a.isAfter(b) ? a : b;
	}

	private static LocalDate min(LocalDate a, LocalDate b) {
		return a.isBefore(b) ? a : b;
	}
}

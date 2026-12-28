package com.bookmybus.fleet;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.component.annotations.ReferencePolicyOption;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.bookmybus.api.dto.AffectedPassenger;
import com.bookmybus.api.dto.BusDTO;
import com.bookmybus.api.dto.ComplianceDTO;
import com.bookmybus.api.dto.ComplianceReport;
import com.bookmybus.api.dto.DriverDTO;
import com.bookmybus.api.dto.FleetAlert;
import com.bookmybus.api.dto.GenerationResult;
import com.bookmybus.api.dto.GenerationResult.CreatedTrip;
import com.bookmybus.api.dto.GenerationResult.SkippedDate;
import com.bookmybus.api.dto.MaintenanceDTO;
import com.bookmybus.api.dto.MaintenanceResult;
import com.bookmybus.api.dto.RouteDTO;
import com.bookmybus.api.dto.SeatMap;
import com.bookmybus.api.dto.StopDTO;
import com.bookmybus.api.dto.TimetableRequest;
import com.bookmybus.api.dto.TripAtRisk;
import com.bookmybus.api.dto.TripDisruption;
import com.bookmybus.api.dto.TripRequest;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.exception.ScheduleConflictException;
import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.BusStatus;
import com.bookmybus.api.model.BusType;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.DriverStatus;
import com.bookmybus.api.model.LayoutType;
import com.bookmybus.api.model.MaintenanceRecord;
import com.bookmybus.api.model.MaintenanceType;
import com.bookmybus.api.model.NotificationType;
import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.RouteStop;
import com.bookmybus.api.model.SeatLayout;
import com.bookmybus.api.model.Timetable;
import com.bookmybus.api.model.Trip;
import com.bookmybus.api.model.TripStatus;
import com.bookmybus.api.service.DatabaseService;
import com.bookmybus.api.service.FeedbackService;
import com.bookmybus.api.service.FleetService;
import com.bookmybus.api.service.TripPassengerProvider;
import com.bookmybus.fleet.internal.AssignmentValidator;
import com.bookmybus.fleet.internal.BusDao;
import com.bookmybus.fleet.internal.ComplianceRules;
import com.bookmybus.fleet.internal.DriverDao;
import com.bookmybus.fleet.internal.MaintenanceDao;
import com.bookmybus.fleet.internal.RouteDao;
import com.bookmybus.fleet.internal.RouteRules;
import com.bookmybus.fleet.internal.Schema;
import com.bookmybus.fleet.internal.SeatLayoutDao;
import com.bookmybus.fleet.internal.SeatMapBuilder;
import com.bookmybus.fleet.internal.Settings;
import com.bookmybus.fleet.internal.TimetableDao;
import com.bookmybus.fleet.internal.TripDao;

/**
 * Module 2 - Route, Fleet & Trip Scheduling (owner: Tan Zec Vone).
 *
 * A Declarative Services component registered in the OSGi service registry under
 * {@link FleetService}. It requires {@link DatabaseService} (mandatory, static) and
 * uses two services of other modules through optional, dynamic references, so this
 * bundle runs on its own and picks them up the moment they are installed:
 * <ul>
 * <li>{@link TripPassengerProvider} (Module 3) - who is booked on a trip;</li>
 * <li>{@link FeedbackService} (Module 5) - sends the delay/cancel notices.</li>
 * </ul>
 * Scheduling settings come from Configuration Admin (PID com.bookmybus.fleet) and can be
 * changed at runtime, e.g. {@code config:property-set -p com.bookmybus.fleet turnaroundBufferMinutes 45}.
 */
@Component(service = FleetService.class, configurationPid = "com.bookmybus.fleet", immediate = true)
@Designate(ocd = FleetServiceImpl.Config.class)
public class FleetServiceImpl implements FleetService {

	@ObjectClassDefinition(name = "BookMyBus fleet scheduling", description = "Module 2 scheduling rules")
	public @interface Config {

		@AttributeDefinition(min = "0", description = "Minutes a bus/driver needs between two trips")
		int turnaroundBufferMinutes() default 30;

		@AttributeDefinition(min = "1", description = "Days from a routine service to the next one")
		int serviceIntervalDays() default 90;

		@AttributeDefinition(min = "0", description = "Default window for expiry alerts, in days")
		int alertWindowDays() default 30;

		@AttributeDefinition(min = "1", description = "Most days one timetable generation run may cover")
		int maxGenerationDays() default 92;
	}

	private static final Logger LOG = LoggerFactory.getLogger(FleetServiceImpl.class);
	private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");
	private static final String PLATE_PATTERN = "^[A-Z]{1,3}\\d{1,4}[A-Z]?$";
	private static final String PHONE_PATTERN = "^01\\d{8,9}$";
	private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	@Reference
	private DatabaseService db;

	private volatile FeedbackService feedbackService;
	private volatile TripPassengerProvider passengerProvider;
	private volatile Settings settings;

	private final RouteDao routeDao = new RouteDao();
	private final SeatLayoutDao layoutDao = new SeatLayoutDao();
	private final BusDao busDao = new BusDao();
	private final DriverDao driverDao = new DriverDao();
	private final TripDao tripDao = new TripDao();
	private final TimetableDao timetableDao = new TimetableDao();
	private final MaintenanceDao maintenanceDao = new MaintenanceDao();
	private final ComplianceRules complianceRules = new ComplianceRules(maintenanceDao);
	private final AssignmentValidator validator = new AssignmentValidator(tripDao, complianceRules);

	/** Used by the OSGi runtime. */
	public FleetServiceImpl() {
	}

	/** Used by the tests, which supply their own database and clock. */
	FleetServiceImpl(DatabaseService db, Settings settings) throws FleetException {
		this.db = db;
		this.settings = settings;
		initialise();
	}

	// ---------------- component life cycle ----------------

	@Activate
	void activate(Config config) throws FleetException {
		settings = toSettings(config);
		initialise();
		LOG.info("FleetService (Module 2) active: turnaround buffer {} min", settings.turnaroundBufferMinutes());
	}

	@Modified
	void modified(Config config) {
		settings = toSettings(config);
		LOG.info("FleetService settings changed: turnaround {} min, service interval {} days, alert window {} days",
				settings.turnaroundBufferMinutes(), settings.serviceIntervalDays(), settings.alertWindowDays());
	}

	private static Settings toSettings(Config config) {
		return new Settings(config.turnaroundBufferMinutes(), config.serviceIntervalDays(), config.alertWindowDays(),
				config.maxGenerationDays(), Clock.system(MALAYSIA));
	}

	/** Creates the tables and the two standard seat layouts on first start. */
	private void initialise() throws FleetException {
		inTransaction(c -> {
			Schema.create(c);
			if (layoutDao.findAll(c).isEmpty()) {
				layoutDao.insert(c, new SeatLayout(null, "VIP 2+1 (27 seats)", LayoutType.VIP_2_1, 9, 0));
				layoutDao.insert(c, new SeatLayout(null, "Standard 2+2 (44 seats)", LayoutType.STANDARD_2_2, 10, 4));
			}
			return null;
		});
	}

	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC,
			policyOption = ReferencePolicyOption.GREEDY, unbind = "unbindFeedbackService")
	void bindFeedbackService(FeedbackService service) {
		feedbackService = service;
		LOG.info("FeedbackService (Module 5) bound: trip delay/cancel notices will be sent");
	}

	void unbindFeedbackService(FeedbackService service) {
		if (feedbackService == service) {
			feedbackService = null;
			LOG.info("FeedbackService (Module 5) unbound: notices will only be logged");
		}
	}

	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC,
			policyOption = ReferencePolicyOption.GREEDY, unbind = "unbindPassengerProvider")
	void bindPassengerProvider(TripPassengerProvider provider) {
		passengerProvider = provider;
		LOG.info("TripPassengerProvider (Module 3) bound: delayed/cancelled trips will reach booked passengers");
	}

	void unbindPassengerProvider(TripPassengerProvider provider) {
		if (passengerProvider == provider) {
			passengerProvider = null;
			LOG.info("TripPassengerProvider (Module 3) unbound");
		}
	}

	// ---------------- routes and stops ----------------

	@Override
	public Route saveRoute(RouteDTO dto) throws FleetException {
		required(dto, "route details");
		return inTransaction(c -> {
			if (dto.routeId() == null) {
				Route route = new Route(null, dto.routeFrom(), dto.routeTo(), dto.distanceKm(), dto.durationMinutes());
				RouteRules.validateEndpoints(route);
				RouteRules.validateNumbers(route);
				if (routeDao.findByEndpoints(c, route.getRouteFrom(), route.getRouteTo()).isPresent()) {
					throw new FleetException("Route " + route.getName() + " already exists");
				}
				return findRoute(c, routeDao.insert(c, route));
			}
			Route route = findRoute(c, dto.routeId());
			boolean endpointsChange = (dto.routeFrom() != null && !dto.routeFrom().trim().equalsIgnoreCase(route.getRouteFrom()))
					|| (dto.routeTo() != null && !dto.routeTo().trim().equalsIgnoreCase(route.getRouteTo()));
			if (endpointsChange && routeDao.inUse(c, route.getRouteId())) {
				throw new FleetException("Cannot change the origin/destination of route #" + route.getRouteId()
						+ ": trips or timetables already use it. Create a new route instead");
			}
			if (dto.routeFrom() != null) route.setRouteFrom(dto.routeFrom());
			if (dto.routeTo() != null) route.setRouteTo(dto.routeTo());
			if (dto.distanceKm() != null) route.setDistanceKm(dto.distanceKm());
			if (dto.durationMinutes() != null) route.setDurationMinutes(dto.durationMinutes());
			RouteRules.validateEndpoints(route);
			RouteRules.validateNumbers(route);
			if (endpointsChange) {
				var clash = routeDao.findByEndpoints(c, route.getRouteFrom(), route.getRouteTo());
				if (clash.isPresent() && !clash.get().getRouteId().equals(route.getRouteId())) {
					throw new FleetException("Route " + route.getName() + " already exists");
				}
			}
			// the stops must still fit inside a shorter route
			RouteRules.validateStops(route, route.getStops());
			routeDao.update(c, route);
			return findRoute(c, route.getRouteId());
		});
	}

	@Override
	public void deleteRoute(Long routeId) throws FleetException {
		inTransaction(c -> {
			Route route = findRoute(c, routeId);
			if (routeDao.inUse(c, routeId)) {
				throw new FleetException("Cannot delete route " + route.getName() + ": trips or timetables use it");
			}
			routeDao.delete(c, routeId);
			return null;
		});
	}

	@Override
	public Route getRoute(Long routeId) throws FleetException {
		return inTransaction(c -> findRoute(c, routeId));
	}

	@Override
	public List<Route> listRoutes() throws FleetException {
		return inTransaction(routeDao::findAll);
	}

	@Override
	public RouteStop addStop(Long routeId, StopDTO dto) throws FleetException {
		required(dto, "stop details");
		return inTransaction(c -> {
			Route route = findRoute(c, routeId);
			List<RouteStop> stops = new ArrayList<>(route.getStops());
			int order = dto.stopOrder() != null ? dto.stopOrder() : stops.size() + 1;
			if (order < 1 || order > stops.size() + 1) {
				throw new FleetException("Stop order must be between 1 and " + (stops.size() + 1));
			}
			// make room: stops at or after the new position move one place down
			List<RouteStop> shifted = new ArrayList<>();
			for (RouteStop s : stops) {
				if (s.getStopOrder() >= order) {
					s.setStopOrder(s.getStopOrder() + 1);
					shifted.add(s);
				}
			}
			String name = dto.stopName() == null ? null : dto.stopName().trim();
			RouteStop stop = new RouteStop(null, routeId, name, order, dto.kmFromOrigin(), dto.minutesFromOrigin());
			stops.add(stop);
			RouteRules.validateStops(route, stops);
			for (RouteStop s : shifted) {
				routeDao.updateStopOrder(c, s.getStopId(), s.getStopOrder());
			}
			stop.setStopId(routeDao.insertStop(c, stop));
			return stop;
		});
	}

	@Override
	public void removeStop(Long routeId, Long stopId) throws FleetException {
		inTransaction(c -> {
			findRoute(c, routeId);
			if (routeDao.deleteStop(c, routeId, required(stopId, "stop id")) == 0) {
				throw new FleetException("Route #" + routeId + " has no stop with id " + stopId);
			}
			int order = 1;
			for (RouteStop s : routeDao.stops(c, routeId)) {
				routeDao.updateStopOrder(c, s.getStopId(), order++);
			}
			return null;
		});
	}

	// ---------------- seat layouts ----------------

	@Override
	public SeatLayout createSeatLayout(LayoutType type, String name, int rows, int backRowSeats)
			throws FleetException {
		required(type, "layout type");
		if (rows < 1 || rows > 20) {
			throw new FleetException("rows must be between 1 and 20");
		}
		if (backRowSeats < 0 || backRowSeats > 8) {
			throw new FleetException("back row seats must be between 0 and 8");
		}
		SeatLayout layout = new SeatLayout(null, null, type, rows, backRowSeats);
		layout.setName(isBlank(name) ? type.getLabel() + " (" + layout.getTotalSeats() + " seats)" : name.trim());
		return inTransaction(c -> {
			if (layoutDao.findByName(c, layout.getName()).isPresent()) {
				throw new FleetException("A seat layout named '" + layout.getName() + "' already exists");
			}
			layout.setLayoutId(layoutDao.insert(c, layout));
			return layout;
		});
	}

	@Override
	public List<SeatLayout> listSeatLayouts() throws FleetException {
		return inTransaction(layoutDao::findAll);
	}

	@Override
	public void deleteSeatLayout(Long layoutId) throws FleetException {
		inTransaction(c -> {
			SeatLayout layout = findLayout(c, layoutId);
			if (layoutDao.usedByBuses(c, layoutId)) {
				throw new FleetException("Cannot delete seat layout '" + layout.getName() + "': buses use it");
			}
			layoutDao.delete(c, layoutId);
			return null;
		});
	}

	@Override
	public SeatMap getSeatMap(Long layoutId) throws FleetException {
		return inTransaction(c -> SeatMapBuilder.build(findLayout(c, layoutId)));
	}

	// ---------------- buses ----------------

	@Override
	public Bus saveBus(BusDTO dto) throws FleetException {
		required(dto, "bus details");
		return inTransaction(c -> {
			if (dto.busId() == null) {
				Bus bus = new Bus();
				bus.setPlateNumber(normalisePlate(dto.plateNumber()));
				if (busDao.findByPlate(c, bus.getPlateNumber()).isPresent()) {
					throw new FleetException("A bus with plate number " + bus.getPlateNumber() + " already exists");
				}
				SeatLayout layout = findLayout(c, required(dto.seatLayoutId(), "seat layout id"));
				bus.setSeatLayoutId(layout.getLayoutId());
				bus.setSeats(layout.getTotalSeats());
				bus.setBusName(dto.busName());
				bus.setBusType(dto.busType());
				bus.setStatus(dto.status() != null ? dto.status() : BusStatus.ACTIVE);
				bus.setRoadTaxExpiry(dto.roadTaxExpiry());
				bus.setPermitExpiry(dto.permitExpiry());
				bus.setNextServiceDue(dto.nextServiceDue());
				return findBus(c, busDao.insert(c, bus));
			}
			Bus bus = findBus(c, dto.busId());
			boolean hasUpcomingTrips = !tripDao.findUpcomingForBus(c, bus.getBusId(), now()).isEmpty();
			if (dto.plateNumber() != null) {
				String plate = normalisePlate(dto.plateNumber());
				var other = busDao.findByPlate(c, plate);
				if (other.isPresent() && !other.get().getBusId().equals(bus.getBusId())) {
					throw new FleetException("A bus with plate number " + plate + " already exists");
				}
				bus.setPlateNumber(plate);
			}
			if (dto.seatLayoutId() != null && !dto.seatLayoutId().equals(bus.getSeatLayoutId())) {
				if (hasUpcomingTrips) {
					throw new FleetException("Cannot change the seat layout of bus " + bus.getPlateNumber()
							+ ": it has upcoming trips. Reassign those trips first");
				}
				SeatLayout layout = findLayout(c, dto.seatLayoutId());
				bus.setSeatLayoutId(layout.getLayoutId());
				bus.setSeats(layout.getTotalSeats());
			}
			if (dto.status() == BusStatus.RETIRED && hasUpcomingTrips) {
				throw new FleetException("Cannot retire bus " + bus.getPlateNumber()
						+ ": it has upcoming trips. Reassign those trips first");
			}
			if (dto.busName() != null) bus.setBusName(dto.busName());
			if (dto.busType() != null) bus.setBusType(dto.busType());
			if (dto.status() != null) bus.setStatus(dto.status());
			if (dto.roadTaxExpiry() != null) bus.setRoadTaxExpiry(dto.roadTaxExpiry());
			if (dto.permitExpiry() != null) bus.setPermitExpiry(dto.permitExpiry());
			if (dto.nextServiceDue() != null) bus.setNextServiceDue(dto.nextServiceDue());
			busDao.update(c, bus);
			return findBus(c, bus.getBusId());
		});
	}

	@Override
	public void deleteBus(Long busId) throws FleetException {
		inTransaction(c -> {
			Bus bus = findBus(c, busId);
			if (busDao.hasTripsOrTimetables(c, busId)) {
				throw new FleetException("Cannot delete bus " + bus.getPlateNumber()
						+ ": it has trips or timetables on record. Set its status to RETIRED instead");
			}
			busDao.delete(c, busId);
			return null;
		});
	}

	@Override
	public Bus getBus(Long busId) throws FleetException {
		return inTransaction(c -> findBus(c, busId));
	}

	@Override
	public List<Bus> listBuses() throws FleetException {
		return inTransaction(busDao::findAll);
	}

	@Override
	public List<Bus> getBusesByType(BusType type) throws FleetException {
		required(type, "bus type");
		return inTransaction(c -> busDao.findByType(c, type));
	}

	@Override
	public List<Bus> getAvailableBuses(LocalDateTime from, LocalDateTime to) throws FleetException {
		requirePeriod(from, to);
		int buffer = settings.turnaroundBufferMinutes();
		return inTransaction(c -> {
			List<Bus> free = new ArrayList<>();
			for (Bus bus : busDao.findAll(c)) {
				if (bus.getStatus() == BusStatus.ACTIVE
						&& validator.busProblems(c, bus, from, to, null, buffer).isEmpty()) {
					free.add(bus);
				}
			}
			return free;
		});
	}

	// ---------------- drivers ----------------

	@Override
	public Driver saveDriver(DriverDTO dto) throws FleetException {
		required(dto, "driver details");
		return inTransaction(c -> {
			if (dto.driverId() == null) {
				Driver driver = new Driver();
				if (isBlank(dto.fullName())) {
					throw new FleetException("Driver name is mandatory");
				}
				driver.setFullName(dto.fullName().trim());
				driver.setLicenceNumber(normaliseLicence(dto.licenceNumber()));
				if (driverDao.findByLicence(c, driver.getLicenceNumber()).isPresent()) {
					throw new FleetException("A driver with licence number " + driver.getLicenceNumber()
							+ " already exists");
				}
				driver.setLicenceExpiry(required(dto.licenceExpiry(), "licence expiry date"));
				driver.setPhone(validPhone(dto.phone()));
				driver.setStatus(dto.status() != null ? dto.status() : DriverStatus.ACTIVE);
				return findDriver(c, driverDao.insert(c, driver));
			}
			Driver driver = findDriver(c, dto.driverId());
			if (dto.licenceNumber() != null) {
				String licence = normaliseLicence(dto.licenceNumber());
				var other = driverDao.findByLicence(c, licence);
				if (other.isPresent() && !other.get().getDriverId().equals(driver.getDriverId())) {
					throw new FleetException("Licence number " + licence + " belongs to another driver");
				}
				driver.setLicenceNumber(licence);
			}
			if (!isBlank(dto.fullName())) driver.setFullName(dto.fullName().trim());
			if (dto.licenceExpiry() != null) driver.setLicenceExpiry(dto.licenceExpiry());
			if (dto.phone() != null) driver.setPhone(validPhone(dto.phone()));
			if (dto.status() != null) driver.setStatus(dto.status());
			driverDao.update(c, driver);
			return findDriver(c, driver.getDriverId());
		});
	}

	@Override
	public void deleteDriver(Long driverId) throws FleetException {
		inTransaction(c -> {
			Driver driver = findDriver(c, driverId);
			if (driverDao.hasTripsOrTimetables(c, driverId)) {
				throw new FleetException("Cannot delete driver " + driver.getFullName()
						+ ": the driver has trips or timetables on record. Set the status to INACTIVE instead");
			}
			driverDao.delete(c, driverId);
			return null;
		});
	}

	@Override
	public Driver getDriver(Long driverId) throws FleetException {
		return inTransaction(c -> findDriver(c, driverId));
	}

	@Override
	public List<Driver> listDrivers() throws FleetException {
		return inTransaction(driverDao::findAll);
	}

	@Override
	public List<Driver> getAvailableDrivers(LocalDateTime from, LocalDateTime to) throws FleetException {
		requirePeriod(from, to);
		int buffer = settings.turnaroundBufferMinutes();
		return inTransaction(c -> {
			List<Driver> free = new ArrayList<>();
			for (Driver driver : driverDao.findByStatus(c, DriverStatus.ACTIVE)) {
				if (validator.driverProblems(c, driver, from, to, null, buffer).isEmpty()) {
					free.add(driver);
				}
			}
			return free;
		});
	}

	@Override
	public List<Trip> getDriverSchedule(Long driverId, LocalDate from, LocalDate to) throws FleetException {
		LocalDate start = from != null ? from : today();
		LocalDate end = to != null ? to : start.plusDays(7);
		if (end.isBefore(start)) {
			throw new FleetException("'to' cannot be before 'from'");
		}
		return inTransaction(c -> {
			findDriver(c, driverId);
			return tripDao.findForDriver(c, driverId, start.atStartOfDay(), end.atTime(LocalTime.MAX));
		});
	}

	// ---------------- trips ----------------

	@Override
	public Trip scheduleTrip(TripRequest request) throws FleetException {
		required(request, "trip details");
		LocalDateTime departure = required(request.departureTime(), "departure time");
		return inTransaction(c -> {
			Route route = findRoute(c, required(request.routeId(), "route id"));
			Bus bus = findBus(c, required(request.busId(), "bus id"));
			Driver driver = findDriver(c, required(request.driverId(), "driver id"));
			LocalDateTime arrival = arrivalFor(route, departure, request.arrivalTime());
			if (!departure.isAfter(now())) {
				throw new FleetException("Departure time " + DAY_TIME.format(departure) + " is in the past");
			}
			requireSeats(bus);
			validator.check(c, bus, driver, departure, arrival, null, settings.turnaroundBufferMinutes());
			return findTrip(c, tripDao.insert(c, newTrip(route, bus, driver, departure, arrival, null)));
		});
	}

	@Override
	public Trip getTrip(Long tripId) throws FleetException {
		return inTransaction(c -> findTrip(c, tripId));
	}

	@Override
	public List<Trip> listTrips(LocalDate date, Long routeId, TripStatus status) throws FleetException {
		return inTransaction(c -> {
			List<Trip> trips = date != null ? tripDao.findByDate(c, date) : tripDao.findAll(c);
			return trips.stream()
					.filter(t -> routeId == null || routeId.equals(t.getRouteId()))
					.filter(t -> status == null || status == t.getStatus())
					.toList();
		});
	}

	@Override
	public List<Trip> searchTrips(String from, String to, LocalDate date) throws FleetException {
		if (isBlank(from) || isBlank(to)) {
			throw new FleetException("Both 'from' and 'to' are required");
		}
		required(date, "travel date");
		return inTransaction(c -> {
			LocalDateTime now = now();
			Map<Long, Route> routes = new HashMap<>();
			List<Trip> found = new ArrayList<>();
			for (Trip trip : tripDao.findByDate(c, date)) {
				if (!trip.getStatus().isUpcoming() || !trip.getDepartureTime().isAfter(now)) {
					continue;
				}
				Route route = routes.get(trip.getRouteId());
				if (route == null) {
					route = findRoute(c, trip.getRouteId());
					routes.put(trip.getRouteId(), route);
				}
				if (route.serves(from, to)) {
					found.add(trip);
				}
			}
			return found;
		});
	}

	@Override
	public Trip assignBusAndDriver(Long tripId, Long busId, Long driverId) throws FleetException {
		if (busId == null && driverId == null) {
			throw new FleetException("Give a bus and/or a driver to reassign");
		}
		return inTransaction(c -> {
			Trip trip = findTrip(c, tripId);
			requireUpcoming(trip, "reassigned");
			Bus bus = findBus(c, busId != null ? busId : trip.getBusId());
			Driver driver = findDriver(c, driverId != null ? driverId : trip.getDriverId());
			requireSeats(bus);
			int booked = trip.getBookedSeats();
			if (bus.getSeats() < booked) {
				throw new FleetException("Bus " + bus.getPlateNumber() + " has only " + bus.getSeats() + " seats but "
						+ booked + " seats are already booked on trip #" + tripId);
			}
			validator.check(c, bus, driver, trip.getDepartureTime(), trip.getArrivalTime(), tripId,
					settings.turnaroundBufferMinutes());
			trip.setBusId(bus.getBusId());
			trip.setDriverId(driver.getDriverId());
			trip.setTotalSeats(bus.getSeats());
			trip.setAvailableSeats(bus.getSeats() - booked);
			tripDao.update(c, trip);
			return findTrip(c, tripId);
		});
	}

	@Override
	public TripDisruption delayTrip(Long tripId, int minutes, String reason) throws FleetException {
		if (minutes < 1 || minutes > 720) {
			throw new FleetException("A delay must be between 1 and 720 minutes");
		}
		String why = requireReason(reason);
		Trip delayed = inTransaction(c -> {
			Trip trip = findTrip(c, tripId);
			requireUpcoming(trip, "delayed");
			trip.setDepartureTime(trip.getDepartureTime().plusMinutes(minutes));
			trip.setArrivalTime(trip.getArrivalTime().plusMinutes(minutes));
			trip.setDelayMinutes(trip.getDelayMinutes() + minutes);
			trip.setStatus(TripStatus.DELAYED);
			trip.setStatusReason(why);
			tripDao.update(c, trip);
			return findTrip(c, tripId);
		});
		// only after the change is committed, so nobody hears about a change that was rolled back
		return notifyPassengers(delayed, NotificationType.TRIP_DELAYED);
	}

	@Override
	public TripDisruption cancelTrip(Long tripId, String reason) throws FleetException {
		String why = requireReason(reason);
		Trip cancelled = inTransaction(c -> {
			Trip trip = findTrip(c, tripId);
			requireUpcoming(trip, "cancelled");
			trip.setStatus(TripStatus.CANCELLED);
			trip.setStatusReason(why);
			tripDao.update(c, trip);
			return findTrip(c, tripId);
		});
		return notifyPassengers(cancelled, NotificationType.TRIP_CANCELLED);
	}

	@Override
	public Trip markDeparted(Long tripId) throws FleetException {
		return inTransaction(c -> {
			Trip trip = findTrip(c, tripId);
			requireUpcoming(trip, "marked as departed");
			trip.setStatus(TripStatus.DEPARTED);
			tripDao.update(c, trip);
			return trip;
		});
	}

	@Override
	public Trip markCompleted(Long tripId) throws FleetException {
		return inTransaction(c -> {
			Trip trip = findTrip(c, tripId);
			if (trip.getStatus() != TripStatus.DEPARTED) {
				throw new FleetException("Trip #" + tripId + " is " + trip.getStatus()
						+ "; only a DEPARTED trip can be completed");
			}
			trip.setStatus(TripStatus.COMPLETED);
			tripDao.update(c, trip);
			return trip;
		});
	}

	@Override
	public SeatMap getTripSeatMap(Long tripId) throws FleetException {
		return inTransaction(c -> {
			Bus bus = findBus(c, findTrip(c, tripId).getBusId());
			if (bus.getSeatLayoutId() == null) {
				throw new FleetException("Bus " + bus.getPlateNumber() + " has no seat layout");
			}
			return SeatMapBuilder.build(findLayout(c, bus.getSeatLayoutId()));
		});
	}

	@Override
	public List<TripAtRisk> getTripsAtRisk(int days) throws FleetException {
		int window = days > 0 ? days : 7;
		int buffer = settings.turnaroundBufferMinutes();
		return inTransaction(c -> {
			LocalDateTime now = now();
			List<TripAtRisk> atRisk = new ArrayList<>();
			for (Trip t : tripDao.findUpcomingBetween(c, now, now.plusDays(window))) {
				List<String> problems = validator.problems(c, findBus(c, t.getBusId()), findDriver(c, t.getDriverId()),
						t.getDepartureTime(), t.getArrivalTime(), t.getTripId(), buffer);
				if (!problems.isEmpty()) {
					atRisk.add(toTripAtRisk(t, problems));
				}
			}
			return atRisk;
		});
	}

	// ---------------- timetables ----------------

	@Override
	public Timetable saveTimetable(TimetableRequest request) throws FleetException {
		required(request, "timetable details");
		required(request.departureTime(), "departure time");
		LocalDate validFrom = required(request.validFrom(), "valid-from date");
		LocalDate validTo = required(request.validTo(), "valid-to date");
		if (validTo.isBefore(validFrom)) {
			throw new FleetException("valid-to cannot be before valid-from");
		}
		if (request.operatingDays() == null || request.operatingDays().isEmpty()) {
			throw new FleetException("Choose at least one operating day");
		}
		return inTransaction(c -> {
			Route route = findRoute(c, required(request.routeId(), "route id"));
			if (route.getDurationMinutes() == null) {
				throw new FleetException("Route " + route.getName() + " needs a travel time before it can have a timetable");
			}
			Bus bus = findBus(c, required(request.busId(), "bus id"));
			requireSeats(bus);
			Driver driver = findDriver(c, required(request.driverId(), "driver id"));
			// the same route cannot have two active timetables leaving at the same time on the same day
			for (Timetable other : timetableDao.findAll(c)) {
				if (other.isActive()
						&& other.getRouteId().equals(route.getRouteId())
						&& other.getDepartureTime().equals(request.departureTime())
						&& !other.getValidFrom().isAfter(validTo)
						&& !validFrom.isAfter(other.getValidTo())
						&& !Collections.disjoint(other.getOperatingDays(), request.operatingDays())) {
					throw new FleetException("Timetable #" + other.getTimetableId() + " already runs " + route.getName()
							+ " at " + other.getDepartureTime() + " on " + days(other.getOperatingDays()) + " from "
							+ other.getValidFrom() + " to " + other.getValidTo()
							+ "; deactivate it or pick another departure time");
				}
			}
			Timetable timetable = new Timetable();
			timetable.setRouteId(route.getRouteId());
			timetable.setBusId(bus.getBusId());
			timetable.setDriverId(driver.getDriverId());
			timetable.setDepartureTime(request.departureTime());
			timetable.setOperatingDays(request.operatingDays());
			timetable.setValidFrom(validFrom);
			timetable.setValidTo(validTo);
			timetable.setActive(true);
			return findTimetable(c, timetableDao.insert(c, timetable));
		});
	}

	@Override
	public List<Timetable> listTimetables() throws FleetException {
		return inTransaction(timetableDao::findAll);
	}

	@Override
	public Timetable getTimetable(Long timetableId) throws FleetException {
		return inTransaction(c -> findTimetable(c, timetableId));
	}

	@Override
	public void deactivateTimetable(Long timetableId) throws FleetException {
		inTransaction(c -> {
			findTimetable(c, timetableId);
			timetableDao.setActive(c, timetableId, false);
			return null;
		});
	}

	@Override
	public void deleteTimetable(Long timetableId) throws FleetException {
		inTransaction(c -> {
			findTimetable(c, timetableId);
			if (timetableDao.hasTrips(c, timetableId)) {
				throw new FleetException("Timetable #" + timetableId
						+ " already generated trips; deactivate it instead of deleting");
			}
			timetableDao.delete(c, timetableId);
			return null;
		});
	}

	@Override
	public GenerationResult generateTimetable(Long timetableId, LocalDate from, LocalDate to) throws FleetException {
		int maxDays = settings.maxGenerationDays();
		int buffer = settings.turnaroundBufferMinutes();
		return inTransaction(c -> {
			Timetable timetable = findTimetable(c, timetableId);
			if (!timetable.isActive()) {
				throw new FleetException("Timetable #" + timetableId + " is inactive");
			}
			LocalDate start = from != null ? from : max(timetable.getValidFrom(), today());
			LocalDate end = to != null ? to : min(timetable.getValidTo(), start.plusDays(maxDays - 1L));
			if (end.isBefore(start)) {
				throw new FleetException("Nothing to generate: 'to' (" + end + ") is before 'from' (" + start + ")");
			}
			long span = ChronoUnit.DAYS.between(start, end) + 1;
			if (span > maxDays) {
				throw new FleetException("Cannot generate " + span + " days at once; the limit is " + maxDays + " days");
			}
			Route route = findRoute(c, timetable.getRouteId());
			Bus bus = findBus(c, timetable.getBusId());
			Driver driver = findDriver(c, timetable.getDriverId());
			LocalDateTime now = now();
			List<CreatedTrip> created = new ArrayList<>();
			List<SkippedDate> skipped = new ArrayList<>();
			for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
				if (!timetable.runsOn(date)) {
					continue; // not an operating day: nothing expected, nothing to report
				}
				LocalDateTime departure = LocalDateTime.of(date, timetable.getDepartureTime());
				LocalDateTime arrival = departure.plusMinutes(route.getDurationMinutes());
				if (tripDao.existsForTimetable(c, timetableId, date)) {
					skipped.add(new SkippedDate(date, List.of("Trip already generated for this date")));
					continue;
				}
				if (!departure.isAfter(now)) {
					skipped.add(new SkippedDate(date, List.of("Departure time has already passed")));
					continue;
				}
				List<String> problems = validator.problems(c, bus, driver, departure, arrival, null, buffer);
				if (!problems.isEmpty()) {
					skipped.add(new SkippedDate(date, problems));
					continue;
				}
				// saved at once so the next dates are clash-checked against it too
				long tripId = tripDao.insert(c, newTrip(route, bus, driver, departure, arrival, timetableId));
				created.add(new CreatedTrip(tripId, departure, arrival));
			}
			return new GenerationResult(timetableId, start, end, created, skipped);
		});
	}

	// ---------------- compliance and maintenance ----------------

	@Override
	public Bus recordCompliance(Long busId, ComplianceDTO dto) throws FleetException {
		if (dto == null || (dto.roadTaxExpiry() == null && dto.permitExpiry() == null && dto.nextServiceDue() == null)) {
			throw new FleetException("Give at least one new date (road tax, permit or next service)");
		}
		return inTransaction(c -> {
			Bus bus = findBus(c, busId);
			if (dto.roadTaxExpiry() != null) bus.setRoadTaxExpiry(dto.roadTaxExpiry());
			if (dto.permitExpiry() != null) bus.setPermitExpiry(dto.permitExpiry());
			if (dto.nextServiceDue() != null) bus.setNextServiceDue(dto.nextServiceDue());
			busDao.update(c, bus);
			return findBus(c, busId);
		});
	}

	@Override
	public ComplianceReport checkBus(Long busId, LocalDate date) throws FleetException {
		LocalDate day = date != null ? date : today();
		return inTransaction(c -> {
			Bus bus = findBus(c, busId);
			List<String> issues = complianceRules.busIssues(c, bus, day);
			return new ComplianceReport("BUS", busId, bus.getPlateNumber(), day, issues.isEmpty(), issues);
		});
	}

	@Override
	public ComplianceReport checkDriver(Long driverId, LocalDate date) throws FleetException {
		LocalDate day = date != null ? date : today();
		return inTransaction(c -> {
			Driver driver = findDriver(c, driverId);
			List<String> issues = complianceRules.driverIssues(driver, day);
			return new ComplianceReport("DRIVER", driverId, driver.getFullName(), day, issues.isEmpty(), issues);
		});
	}

	@Override
	public MaintenanceResult startMaintenance(MaintenanceDTO dto) throws FleetException {
		required(dto, "maintenance details");
		MaintenanceType type = required(dto.maintenanceType(), "maintenance type");
		LocalDate startDate = required(dto.startDate(), "start date");
		if (dto.expectedEndDate() != null && dto.expectedEndDate().isBefore(startDate)) {
			throw new FleetException("The expected end date cannot be before the start date");
		}
		return inTransaction(c -> {
			Bus bus = findBus(c, required(dto.busId(), "bus id"));
			// a bus can only be in one maintenance job at a time
			LocalDate newEnd = dto.expectedEndDate();
			for (MaintenanceRecord other : maintenanceDao.findByBus(c, bus.getBusId())) {
				LocalDate otherEnd = other.getCompletedDate() != null ? other.getCompletedDate() : other.getExpectedEndDate();
				boolean overlaps = (otherEnd == null || !startDate.isAfter(otherEnd))
						&& (newEnd == null || !other.getStartDate().isAfter(newEnd));
				if (overlaps) {
					throw new FleetException("Bus " + bus.getPlateNumber() + " already has maintenance record #"
							+ other.getRecordId() + " (" + other.getMaintenanceType() + ", " + other.getStartDate() + " to "
							+ (otherEnd != null ? otherEnd : "open-ended") + ")"
							+ (other.isOpen() ? "; complete it with fleet:maintenance-complete or choose other dates" : ""));
				}
			}
			MaintenanceRecord record = new MaintenanceRecord();
			record.setBusId(bus.getBusId());
			record.setMaintenanceType(type);
			record.setDescription(isBlank(dto.description()) ? null : dto.description().trim());
			record.setStartDate(startDate);
			record.setExpectedEndDate(dto.expectedEndDate());
			MaintenanceRecord saved = findRecord(c, maintenanceDao.insert(c, record));
			// tell the operator which upcoming trips just lost their bus
			List<TripAtRisk> affected = new ArrayList<>();
			for (Trip t : tripDao.findUpcomingForBus(c, bus.getBusId(), now())) {
				if (saved.blocks(t.getDepartureTime().toLocalDate()) || saved.blocks(t.getArrivalTime().toLocalDate())) {
					affected.add(toTripAtRisk(t, List.of("Bus " + bus.getPlateNumber() + " is in maintenance (record #"
							+ saved.getRecordId() + "); assign another bus")));
				}
			}
			return new MaintenanceResult(saved, affected);
		});
	}

	@Override
	public MaintenanceRecord completeMaintenance(Long recordId, LocalDate completedDate, BigDecimal cost,
			LocalDate nextServiceDue) throws FleetException {
		if (cost != null && cost.signum() < 0) {
			throw new FleetException("The cost cannot be negative");
		}
		return inTransaction(c -> {
			MaintenanceRecord record = findRecord(c, recordId);
			if (!record.isOpen()) {
				throw new FleetException("Maintenance record #" + recordId + " was already completed on "
						+ record.getCompletedDate());
			}
			LocalDate done = completedDate != null ? completedDate : today();
			if (done.isBefore(record.getStartDate())) {
				throw new FleetException("The completion date cannot be before the start date " + record.getStartDate());
			}
			record.setCompletedDate(done);
			record.setCost(cost);
			maintenanceDao.complete(c, record);
			Bus bus = findBus(c, record.getBusId());
			if (record.getMaintenanceType() == MaintenanceType.ROUTINE_SERVICE) {
				bus.setLastServiceDate(done);
				bus.setNextServiceDue(nextServiceDue != null ? nextServiceDue : done.plusDays(settings.serviceIntervalDays()));
			} else if (nextServiceDue != null) {
				bus.setNextServiceDue(nextServiceDue);
			}
			busDao.update(c, bus);
			return findRecord(c, recordId);
		});
	}

	@Override
	public List<MaintenanceRecord> getMaintenanceHistory(Long busId) throws FleetException {
		return inTransaction(c -> {
			findBus(c, busId);
			return maintenanceDao.findByBus(c, busId);
		});
	}

	@Override
	public List<FleetAlert> flagExpiringDocuments(int withinDays) throws FleetException {
		int window = withinDays >= 0 ? withinDays : settings.alertWindowDays();
		LocalDate today = today();
		LocalDate limit = today.plusDays(window);
		return inTransaction(c -> {
			List<FleetAlert> alerts = new ArrayList<>();
			for (Bus bus : busDao.findAll(c)) {
				if (bus.getStatus() == BusStatus.RETIRED) {
					continue;
				}
				addAlert(alerts, "BUS", bus.getBusId(), bus.getPlateNumber(), "ROAD_TAX", bus.getRoadTaxExpiry(), today, limit);
				addAlert(alerts, "BUS", bus.getBusId(), bus.getPlateNumber(), "PERMIT", bus.getPermitExpiry(), today, limit);
				addAlert(alerts, "BUS", bus.getBusId(), bus.getPlateNumber(), "SERVICE", bus.getNextServiceDue(), today, limit);
			}
			for (Driver driver : driverDao.findByStatus(c, DriverStatus.ACTIVE)) {
				addAlert(alerts, "DRIVER", driver.getDriverId(), driver.getFullName(), "LICENCE",
						driver.getLicenceExpiry(), today, limit);
			}
			alerts.sort(Comparator.comparing(FleetAlert::dueDate));
			return alerts;
		});
	}

	// ---------------- notifications (Module 3 + Module 5) ----------------

	private TripDisruption notifyPassengers(Trip trip, NotificationType type) {
		TripPassengerProvider provider = passengerProvider; // read once: dynamic references can change at any time
		FeedbackService feedback = feedbackService;
		List<AffectedPassenger> passengers = List.of();
		if (provider == null) {
			LOG.info("No booking module (TripPassengerProvider) installed: no passengers to notify for trip #{}",
					trip.getTripId());
		} else {
			try {
				passengers = List.copyOf(provider.passengersOf(trip));
			} catch (RuntimeException e) {
				LOG.warn("Could not get the passengers of trip #{} from the booking module", trip.getTripId(), e);
			}
		}
		String message = message(trip, type);
		for (AffectedPassenger p : passengers) {
			if (feedback == null) {
				LOG.info("[SIMULATED NOTIFICATION] to {} (user #{}): {}", p.fullName(), p.userId(), message);
				continue;
			}
			try {
				feedback.notify(p.userId(), type, message);
			} catch (RuntimeException e) {
				LOG.warn("FeedbackService could not notify user #{} about trip #{}", p.userId(), trip.getTripId(), e);
			}
		}
		return new TripDisruption(trip, passengers, feedback != null);
	}

	private static String message(Trip trip, NotificationType type) {
		String what = "Trip #" + trip.getTripId() + " " + trip.getRouteName() + " on " + trip.getServiceDate();
		if (type == NotificationType.TRIP_DELAYED) {
			return what + " is delayed by " + trip.getDelayMinutes() + " min: it now departs at "
					+ TIME.format(trip.getDepartureTime()) + " instead of " + TIME.format(trip.getScheduledDepartureTime())
					+ ". Reason: " + trip.getStatusReason();
		}
		return what + " (" + TIME.format(trip.getScheduledDepartureTime()) + ") has been cancelled. Reason: "
				+ trip.getStatusReason();
	}

	// ---------------- helpers ----------------

	@FunctionalInterface
	private interface Work<T> {
		T run(Connection c) throws SQLException, FleetException;
	}

	/** Runs the work in one database transaction: all of it is saved, or none of it. */
	private <T> T inTransaction(Work<T> work) throws FleetException {
		try (Connection c = db.getConnection()) {
			c.setAutoCommit(false);
			try {
				T result = work.run(c);
				c.commit();
				return result;
			} catch (SQLException | FleetException | RuntimeException e) {
				c.rollback();
				throw e;
			}
		} catch (SQLException e) {
			LOG.error("Database error in FleetService", e);
			throw new FleetException("Database error: " + e.getMessage(), e);
		}
	}

	private LocalDate today() {
		return LocalDate.now(settings.clock());
	}

	private LocalDateTime now() {
		return LocalDateTime.now(settings.clock()).truncatedTo(ChronoUnit.SECONDS);
	}

	private static Trip newTrip(Route route, Bus bus, Driver driver, LocalDateTime departure, LocalDateTime arrival,
			Long timetableId) {
		Trip trip = new Trip();
		trip.setRouteId(route.getRouteId());
		trip.setBusId(bus.getBusId());
		trip.setDriverId(driver.getDriverId());
		trip.setTimetableId(timetableId);
		trip.setServiceDate(departure.toLocalDate());
		trip.setScheduledDepartureTime(departure);
		trip.setDepartureTime(departure);
		trip.setArrivalTime(arrival);
		trip.setStatus(TripStatus.SCHEDULED);
		trip.setTotalSeats(bus.getSeats());
		trip.setAvailableSeats(bus.getSeats());
		return trip;
	}

	/** Arrival = the given arrival, or departure + the route's estimated travel time. */
	private static LocalDateTime arrivalFor(Route route, LocalDateTime departure, LocalDateTime arrival)
			throws FleetException {
		if (arrival != null) {
			if (!arrival.isAfter(departure)) {
				throw new FleetException("The arrival time must be after the departure time");
			}
			return arrival;
		}
		if (route.getDurationMinutes() == null) {
			throw new FleetException("Route " + route.getName()
					+ " has no travel time; give an arrival time or set the route's travel time");
		}
		return departure.plusMinutes(route.getDurationMinutes());
	}

	private static TripAtRisk toTripAtRisk(Trip t, List<String> issues) {
		return new TripAtRisk(t.getTripId(), t.getDepartureTime(), t.getRouteName(), t.getBusId(), t.getPlateNumber(),
				t.getDriverId(), t.getDriverName(), issues);
	}

	private static void addAlert(List<FleetAlert> alerts, String subject, Long id, String name, String item,
			LocalDate due, LocalDate today, LocalDate limit) {
		if (due == null || due.isAfter(limit)) {
			return;
		}
		long daysLeft = ChronoUnit.DAYS.between(today, due);
		alerts.add(new FleetAlert(subject, id, name, item, due, daysLeft, due.isBefore(today) ? "EXPIRED" : "DUE_SOON"));
	}

	private static void requireUpcoming(Trip trip, String action) throws FleetException {
		if (!trip.getStatus().isUpcoming()) {
			throw new FleetException("Trip #" + trip.getTripId() + " is " + trip.getStatus() + " and cannot be " + action);
		}
	}

	private static void requireSeats(Bus bus) throws FleetException {
		if (bus.getSeats() <= 0) {
			throw new FleetException("Bus " + bus.getPlateNumber() + " has no seats; give it a seat layout first");
		}
	}

	private static void requirePeriod(LocalDateTime from, LocalDateTime to) throws FleetException {
		if (from == null || to == null || !to.isAfter(from)) {
			throw new FleetException("'from' and 'to' are required and 'to' must be after 'from'");
		}
	}

	private static String requireReason(String reason) throws FleetException {
		if (isBlank(reason)) {
			throw new FleetException("A reason is required");
		}
		return reason.trim();
	}

	private static <T> T required(T value, String what) throws FleetException {
		if (value == null) {
			throw new FleetException("The " + what + " is required");
		}
		return value;
	}

	private static String days(Collection<DayOfWeek> days) {
		return days.stream().sorted().map(d -> d.name().substring(0, 3)).collect(Collectors.joining(","));
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}

	/** Malaysian plate without spaces, e.g. "WXY 1234" -> WXY1234. */
	static String normalisePlate(String plate) throws FleetException {
		if (isBlank(plate)) {
			throw new FleetException("The plate number is required");
		}
		String normalised = plate.replaceAll("[\\s-]+", "").toUpperCase();
		if (!normalised.matches(PLATE_PATTERN)) {
			throw new FleetException("'" + plate + "' is not a valid Malaysian plate number, e.g. WXY 1234");
		}
		return normalised;
	}

	private static String normaliseLicence(String licence) throws FleetException {
		if (isBlank(licence)) {
			throw new FleetException("The licence number is required");
		}
		return licence.replaceAll("\\s+", "").toUpperCase();
	}

	private static String validPhone(String phone) throws FleetException {
		if (isBlank(phone)) {
			return null;
		}
		String digits = phone.replaceAll("[\\s-]+", "");
		if (!digits.matches(PHONE_PATTERN)) {
			throw new FleetException("Phone must be a Malaysian mobile number, e.g. 0123456789");
		}
		return digits;
	}

	private static LocalDate max(LocalDate a, LocalDate b) {
		return a.isAfter(b) ? a : b;
	}

	private static LocalDate min(LocalDate a, LocalDate b) {
		return a.isBefore(b) ? a : b;
	}

	// ---------------- lookups ----------------

	private Route findRoute(Connection c, Long id) throws SQLException, FleetException {
		return routeDao.find(c, required(id, "route id"))
				.orElseThrow(() -> new FleetException("Route #" + id + " does not exist"));
	}

	private SeatLayout findLayout(Connection c, Long id) throws SQLException, FleetException {
		return layoutDao.find(c, required(id, "seat layout id"))
				.orElseThrow(() -> new FleetException("Seat layout #" + id + " does not exist"));
	}

	private Bus findBus(Connection c, Long id) throws SQLException, FleetException {
		return busDao.find(c, required(id, "bus id"))
				.orElseThrow(() -> new FleetException("Bus #" + id + " does not exist"));
	}

	private Driver findDriver(Connection c, Long id) throws SQLException, FleetException {
		return driverDao.find(c, required(id, "driver id"))
				.orElseThrow(() -> new FleetException("Driver #" + id + " does not exist"));
	}

	private Trip findTrip(Connection c, Long id) throws SQLException, FleetException {
		return tripDao.find(c, required(id, "trip id"))
				.orElseThrow(() -> new FleetException("Trip #" + id + " does not exist"));
	}

	private Timetable findTimetable(Connection c, Long id) throws SQLException, FleetException {
		return timetableDao.find(c, required(id, "timetable id"))
				.orElseThrow(() -> new FleetException("Timetable #" + id + " does not exist"));
	}

	private MaintenanceRecord findRecord(Connection c, Long id) throws SQLException, FleetException {
		return maintenanceDao.find(c, required(id, "maintenance record id"))
				.orElseThrow(() -> new FleetException("Maintenance record #" + id + " does not exist"));
	}

	/** For the tests only. */
	Settings settings() {
		return Objects.requireNonNull(settings);
	}
}

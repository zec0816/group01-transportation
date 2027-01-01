package com.bookmybus.fleet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bookmybus.api.dto.AffectedPassenger;
import com.bookmybus.api.dto.BusDTO;
import com.bookmybus.api.dto.ComplianceDTO;
import com.bookmybus.api.dto.DriverDTO;
import com.bookmybus.api.dto.FleetAlert;
import com.bookmybus.api.dto.GenerationResult;
import com.bookmybus.api.dto.MaintenanceDTO;
import com.bookmybus.api.dto.MaintenanceResult;
import com.bookmybus.api.dto.RouteDTO;
import com.bookmybus.api.dto.SeatMap;
import com.bookmybus.api.dto.StopDTO;
import com.bookmybus.api.dto.TimetableRequest;
import com.bookmybus.api.dto.TripDisruption;
import com.bookmybus.api.dto.TripRequest;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.exception.ScheduleConflictException;
import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.BusStatus;
import com.bookmybus.api.model.BusType;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.DriverStatus;
import com.bookmybus.api.model.MaintenanceRecord;
import com.bookmybus.api.model.MaintenanceType;
import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.SeatLayout;
import com.bookmybus.api.model.Timetable;
import com.bookmybus.api.model.Trip;
import com.bookmybus.api.model.TripStatus;
import com.bookmybus.api.service.DatabaseService;
import com.bookmybus.api.service.FeedbackService;
import com.bookmybus.fleet.internal.Settings;

/**
 * Module 2 tests: FleetServiceImpl against an in-memory H2 database in MySQL mode,
 * with the clock frozen at Monday 4 Jan 2027, 09:00 Malaysian time.
 */
class FleetServiceImplTest {

	private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");
	private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 9, 0);
	private static final LocalDate TOMORROW = NOW.toLocalDate().plusDays(1);
	private static final AtomicInteger DB_COUNTER = new AtomicInteger();

	private FleetServiceImpl fleet;
	private H2Database db;
	private Route route;
	private Bus vipBus;
	private Bus standardBus;
	private Driver ahmad;
	private Driver ahbeng;

	@BeforeEach
	void setUp() throws Exception {
		db = new H2Database("fleet" + DB_COUNTER.incrementAndGet());
		Clock clock = Clock.fixed(NOW.atZone(MALAYSIA).toInstant(), MALAYSIA);
		fleet = new FleetServiceImpl(db, new Settings(30, 90, 30, 92, clock));

		route = fleet.saveRoute(new RouteDTO(null, "Kuala Lumpur", "Penang", 355, 300));
		fleet.addStop(route.getRouteId(), new StopDTO("Tapah", null, 150, 110));
		fleet.addStop(route.getRouteId(), new StopDTO("Ipoh", null, 205, 160));
		List<SeatLayout> layouts = fleet.listSeatLayouts();
		vipBus = fleet.saveBus(new BusDTO(null, "wxy 1234", "Express 1", BusType.AC, layouts.get(0).getLayoutId(),
				null, LocalDate.of(2027, 11, 30), LocalDate.of(2027, 12, 31), null));
		standardBus = fleet.saveBus(new BusDTO(null, "PKN88", "Express 2", BusType.AC, layouts.get(1).getLayoutId(),
				null, LocalDate.of(2027, 11, 30), LocalDate.of(2027, 12, 31), null));
		ahmad = fleet.saveDriver(new DriverDTO(null, "Ahmad Faiz", "d 123 4567", LocalDate.of(2028, 6, 30),
				"0123456789", null));
		ahbeng = fleet.saveDriver(new DriverDTO(null, "Tan Ah Beng", "D7654321", LocalDate.of(2028, 6, 30), null, null));
	}

	private Trip schedule(Bus bus, Driver driver, LocalDateTime departure) throws FleetException {
		return fleet.scheduleTrip(new TripRequest(route.getRouteId(), bus.getBusId(), driver.getDriverId(), departure,
				null));
	}

	private static LocalDateTime tomorrowAt(int hour) {
		return LocalDateTime.of(TOMORROW, LocalTime.of(hour, 0));
	}

	// ---------------- seat layouts ----------------

	@Test
	void standardLayoutsAreSeededAndDrawnWithAnAisle() throws Exception {
		List<SeatLayout> layouts = fleet.listSeatLayouts();
		assertEquals(27, layouts.get(0).getTotalSeats());
		assertEquals(44, layouts.get(1).getTotalSeats());

		SeatMap vip = fleet.getSeatMap(layouts.get(0).getLayoutId());
		assertEquals(java.util.Arrays.asList("1A", "1B", null, "1C"), vip.rows().get(0));
		assertEquals(27, vip.seatNumbers().size());

		SeatMap standard = fleet.getSeatMap(layouts.get(1).getLayoutId());
		assertEquals(List.of("11A", "11B", "11C", "11D"), standard.rows().get(10));
		assertEquals(44, standard.seatNumbers().size());
	}

	@Test
	void layoutUsedByABusCannotBeDeleted() {
		FleetException e = assertThrows(FleetException.class, () -> fleet.deleteSeatLayout(vipBus.getSeatLayoutId()));
		assertTrue(e.getMessage().contains("buses use it"));
	}

	// ---------------- routes and stops ----------------

	@Test
	void stopsAreKeptInOrderAndValidated() throws Exception {
		fleet.addStop(route.getRouteId(), new StopDTO("Rawang", 1, 30, 30));
		assertEquals(List.of("Kuala Lumpur", "Rawang", "Tapah", "Ipoh", "Penang"),
				fleet.getRoute(route.getRouteId()).stopSequence());

		assertThrows(FleetException.class,
				() -> fleet.addStop(route.getRouteId(), new StopDTO("Butterworth", null, 400, 280)), "beyond the route");
		assertThrows(FleetException.class,
				() -> fleet.addStop(route.getRouteId(), new StopDTO("ipoh", null, 300, 280)), "listed twice");
		assertThrows(FleetException.class,
				() -> fleet.addStop(route.getRouteId(), new StopDTO("Penang", null, 300, 280)), "is the destination");
		assertThrows(FleetException.class, () -> fleet.saveRoute(new RouteDTO(null, "kuala lumpur", "penang", 355, 300)),
				"route already exists");
	}

	@Test
	void searchUsesIntermediateStopsInTravelOrder() throws Exception {
		Trip trip = schedule(vipBus, ahmad, tomorrowAt(8));
		assertEquals(List.of(trip.getTripId()),
				fleet.searchTrips("Ipoh", "Penang", TOMORROW).stream().map(Trip::getTripId).toList());
		assertTrue(fleet.searchTrips("Penang", "Ipoh", TOMORROW).isEmpty(), "wrong direction");
		assertTrue(fleet.searchTrips("Ipoh", "Penang", TOMORROW.plusDays(1)).isEmpty(), "other date");
	}

	@Test
	void routeInUseCannotBeDeletedOrRedirected() throws Exception {
		schedule(vipBus, ahmad, tomorrowAt(8));
		assertThrows(FleetException.class, () -> fleet.deleteRoute(route.getRouteId()));
		assertThrows(FleetException.class, () -> fleet.saveRoute(new RouteDTO(route.getRouteId(), null, "Ipoh", null, null)));
	}

	// ---------------- buses and drivers ----------------

	@Test
	void busPlateIsNormalisedAndUniqueAndSeatsComeFromTheLayout() {
		assertEquals("WXY1234", vipBus.getPlateNumber());
		assertEquals(27, vipBus.getSeats());
		assertEquals(44, standardBus.getSeats());
		assertThrows(FleetException.class, () -> fleet.saveBus(new BusDTO(null, "WXY-1234", null, null,
				vipBus.getSeatLayoutId(), null, null, null, null)), "duplicate plate");
		assertThrows(FleetException.class, () -> fleet.saveBus(new BusDTO(null, "12345", null, null,
				vipBus.getSeatLayoutId(), null, null, null, null)), "invalid plate");
		assertThrows(FleetException.class, () -> fleet.saveBus(new BusDTO(null, "ABC1", null, null, null, null, null,
				null, null)), "layout required");
	}

	@Test
	void driverLicenceIsUniqueAndPhoneIsValidated() {
		assertEquals("D1234567", ahmad.getLicenceNumber());
		assertThrows(FleetException.class, () -> fleet.saveDriver(new DriverDTO(null, "Someone", "D1234567",
				LocalDate.of(2028, 1, 1), null, null)));
		assertThrows(FleetException.class, () -> fleet.saveDriver(new DriverDTO(null, "Someone", "X1",
				LocalDate.of(2028, 1, 1), "12345", null)));
	}

	@Test
	void busAndDriverWithTripsCannotBeDeleted() throws Exception {
		schedule(vipBus, ahmad, tomorrowAt(8));
		assertThrows(FleetException.class, () -> fleet.deleteBus(vipBus.getBusId()));
		assertThrows(FleetException.class, () -> fleet.deleteDriver(ahmad.getDriverId()));
		fleet.deleteDriver(ahbeng.getDriverId());
		assertEquals(1, fleet.listDrivers().size());
	}

	// ---------------- scheduling and time clashes ----------------

	@Test
	void arrivalIsWorkedOutFromTheRouteTravelTime() throws Exception {
		Trip trip = schedule(vipBus, ahmad, tomorrowAt(8));
		assertEquals(tomorrowAt(13), trip.getArrivalTime());
		assertEquals(27, trip.getAvailableSeats());
		assertEquals(TripStatus.SCHEDULED, trip.getStatus());
		assertThrows(FleetException.class, () -> schedule(vipBus, ahmad, NOW.minusHours(1)), "past");
	}

	@Test
	void sameBusAndDriverCannotBeOnOverlappingTrips() throws Exception {
		schedule(vipBus, ahmad, tomorrowAt(8)); // 08:00-13:00

		ScheduleConflictException clash = assertThrows(ScheduleConflictException.class,
				() -> schedule(vipBus, ahmad, tomorrowAt(10)));
		assertEquals(2, clash.getReasons().size(), "one reason for the bus, one for the driver");
		assertTrue(clash.getReasons().get(0).startsWith("Time clash: bus WXY1234"));
		assertTrue(clash.getReasons().get(1).startsWith("Time clash: driver Ahmad Faiz"));

		// 13:00 arrival + 30 min turnaround: 13:15 is too early, 13:30 is fine
		assertThrows(ScheduleConflictException.class,
				() -> schedule(vipBus, ahbeng, tomorrowAt(13).plusMinutes(15)));
		Trip next = schedule(vipBus, ahmad, tomorrowAt(13).plusMinutes(30));
		assertEquals(tomorrowAt(18).plusMinutes(30), next.getArrivalTime());
	}

	@Test
	void turnaroundBufferComesFromConfiguration() throws Exception {
		Clock clock = Clock.fixed(NOW.atZone(MALAYSIA).toInstant(), MALAYSIA);
		FleetServiceImpl strict = new FleetServiceImpl(db, new Settings(60, 90, 30, 92, clock));
		strict.scheduleTrip(new TripRequest(route.getRouteId(), vipBus.getBusId(), ahmad.getDriverId(), tomorrowAt(8), null));
		ScheduleConflictException e = assertThrows(ScheduleConflictException.class, () -> strict.scheduleTrip(
				new TripRequest(route.getRouteId(), vipBus.getBusId(), ahmad.getDriverId(), tomorrowAt(13).plusMinutes(30), null)));
		assertTrue(e.getMessage().contains("60-minute"));
	}

	@Test
	void expiredDocumentsAndInactiveDriversBlockScheduling() throws Exception {
		fleet.recordCompliance(vipBus.getBusId(), new ComplianceDTO(NOW.toLocalDate().minusDays(1), null, null));
		fleet.saveDriver(new DriverDTO(ahmad.getDriverId(), null, null, null, null, DriverStatus.ON_LEAVE));

		ScheduleConflictException e = assertThrows(ScheduleConflictException.class,
				() -> schedule(vipBus, ahmad, tomorrowAt(8)));
		assertTrue(e.getReasons().contains("Bus WXY1234 road tax expired on 2027-01-03"));
		assertTrue(e.getReasons().contains("Driver Ahmad Faiz is ON_LEAVE"));

		assertFalse(fleet.checkBus(vipBus.getBusId(), null).compliant());
		assertTrue(fleet.checkBus(standardBus.getBusId(), null).compliant());
	}

	@Test
	void availabilityListsOnlyFreeCompliantBusesAndDrivers() throws Exception {
		schedule(vipBus, ahmad, tomorrowAt(8));
		assertEquals(List.of(standardBus.getBusId()), fleet.getAvailableBuses(tomorrowAt(9), tomorrowAt(10)).stream()
				.map(Bus::getBusId).toList());
		assertEquals(List.of(ahbeng.getDriverId()), fleet.getAvailableDrivers(tomorrowAt(9), tomorrowAt(10)).stream()
				.map(Driver::getDriverId).toList());
	}

	// ---------------- maintenance, trips at risk, reassignment ----------------

	@Test
	void maintenanceBlocksTheBusAndReassignmentFixesTheTrip() throws Exception {
		Trip trip = schedule(standardBus, ahbeng, tomorrowAt(8));

		MaintenanceResult result = fleet.startMaintenance(new MaintenanceDTO(standardBus.getBusId(),
				MaintenanceType.REPAIR, "Air-cond compressor", TOMORROW, TOMORROW));
		assertEquals(List.of(trip.getTripId()),
				result.tripsNeedingReassignment().stream().map(t -> t.tripId()).toList());
		assertEquals(1, fleet.getTripsAtRisk(14).size());

		Trip moved = fleet.assignBusAndDriver(trip.getTripId(), vipBus.getBusId(), null);
		assertEquals("WXY1234", moved.getPlateNumber());
		assertEquals(27, moved.getTotalSeats());
		assertTrue(fleet.getTripsAtRisk(14).isEmpty());
	}

	@Test
	void reassigningToASmallerBusIsRefusedWhenTooManySeatsAreBooked() throws Exception {
		Trip trip = schedule(standardBus, ahbeng, tomorrowAt(8));
		db.execute("UPDATE trip SET available_seats = 10 WHERE trip_id = " + trip.getTripId()); // 34 booked (Module 3)
		FleetException e = assertThrows(FleetException.class,
				() -> fleet.assignBusAndDriver(trip.getTripId(), vipBus.getBusId(), null));
		assertTrue(e.getMessage().contains("34 seats are already booked"));
	}

	@Test
	void completingARoutineServiceResetsTheNextServiceDate() throws Exception {
		MaintenanceRecord record = fleet.startMaintenance(new MaintenanceDTO(vipBus.getBusId(),
				MaintenanceType.ROUTINE_SERVICE, null, NOW.toLocalDate(), null)).record();
		assertTrue(record.isOpen());
		assertThrows(FleetException.class,
				() -> fleet.completeMaintenance(record.getRecordId(), NOW.toLocalDate().minusDays(1), null, null));

		MaintenanceRecord done = fleet.completeMaintenance(record.getRecordId(), null, new BigDecimal("450.00"), null);
		assertFalse(done.isOpen());
		assertEquals(NOW.toLocalDate().plusDays(90), fleet.getBus(vipBus.getBusId()).getNextServiceDue());
		assertThrows(FleetException.class, () -> fleet.completeMaintenance(record.getRecordId(), null, null, null));
		assertEquals(1, fleet.getMaintenanceHistory(vipBus.getBusId()).size());
	}

	@Test
	void overlappingMaintenanceOnTheSameBusIsRejected() throws Exception {
		LocalDate monday = LocalDate.of(2027, 1, 11);
		MaintenanceRecord repair = fleet.startMaintenance(new MaintenanceDTO(vipBus.getBusId(),
				MaintenanceType.REPAIR, "Air-cond", monday, monday.plusDays(2))).record();
		FleetException e = assertThrows(FleetException.class, () -> fleet.startMaintenance(new MaintenanceDTO(
				vipBus.getBusId(), MaintenanceType.INSPECTION, null, monday.plusDays(2), monday.plusDays(3))));
		assertTrue(e.getMessage().contains("already has maintenance record #" + repair.getRecordId()));

		// the day after it ends, or another bus, is fine
		fleet.startMaintenance(new MaintenanceDTO(vipBus.getBusId(), MaintenanceType.INSPECTION, null,
				monday.plusDays(3), monday.plusDays(3)));
		fleet.startMaintenance(new MaintenanceDTO(standardBus.getBusId(), MaintenanceType.REPAIR, null,
				monday, monday.plusDays(2)));

		// an open-ended job blocks everything after its start until it is completed
		MaintenanceRecord open = fleet.startMaintenance(new MaintenanceDTO(vipBus.getBusId(),
				MaintenanceType.REPAIR, "Gearbox", monday.plusDays(10), null)).record();
		assertThrows(FleetException.class, () -> fleet.startMaintenance(new MaintenanceDTO(vipBus.getBusId(),
				MaintenanceType.INSPECTION, null, monday.plusDays(40), null)));
		fleet.completeMaintenance(open.getRecordId(), monday.plusDays(12), null, null);
		fleet.startMaintenance(new MaintenanceDTO(vipBus.getBusId(), MaintenanceType.INSPECTION, null,
				monday.plusDays(40), null));
	}

	@Test
	void busWithUpcomingTripsCannotBeRetiredOrChangeLayout() throws Exception {
		schedule(vipBus, ahmad, tomorrowAt(8));
		assertThrows(FleetException.class, () -> fleet.saveBus(new BusDTO(vipBus.getBusId(), null, null, null, null,
				BusStatus.RETIRED, null, null, null)));
		assertThrows(FleetException.class, () -> fleet.saveBus(new BusDTO(vipBus.getBusId(), null, null, null,
				standardBus.getSeatLayoutId(), null, null, null, null)));
	}

	// ---------------- timetables ----------------

	@Test
	void timetableGeneratesTripsAndExplainsSkippedDates() throws Exception {
		// Mon/Wed/Fri at 08:00 for two weeks; today (Mon 4 Jan) 08:00 has already passed
		Timetable tt = fleet.saveTimetable(new TimetableRequest(route.getRouteId(), standardBus.getBusId(),
				ahbeng.getDriverId(), LocalTime.of(8, 0), EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
				NOW.toLocalDate(), NOW.toLocalDate().plusDays(13)));
		// the bus is in the workshop on Wed 13 Jan
		fleet.startMaintenance(new MaintenanceDTO(standardBus.getBusId(), MaintenanceType.REPAIR, null,
				LocalDate.of(2027, 1, 13), LocalDate.of(2027, 1, 13)));

		GenerationResult first = fleet.generateTimetable(tt.getTimetableId(), NOW.toLocalDate(), null);
		assertEquals(4, first.created().size()); // 6, 8, 11, 15 Jan
		assertEquals(2, first.skipped().size());
		assertEquals("Departure time has already passed", first.skipped().get(0).reasons().get(0));
		assertTrue(first.skipped().get(1).reasons().get(0).contains("is in maintenance"));

		GenerationResult again = fleet.generateTimetable(tt.getTimetableId(), NOW.toLocalDate(), null);
		assertEquals(0, again.created().size());
		assertTrue(again.skipped().stream().anyMatch(s -> s.reasons().contains("Trip already generated for this date")));

		assertThrows(FleetException.class, () -> fleet.deleteTimetable(tt.getTimetableId()));
		fleet.deactivateTimetable(tt.getTimetableId());
		assertThrows(FleetException.class, () -> fleet.generateTimetable(tt.getTimetableId(), null, null));
	}

	@Test
	void timetableSkipsDatesThatClashWithOtherTrips() throws Exception {
		schedule(standardBus, ahmad, LocalDateTime.of(2027, 1, 6, 6, 0)); // Wed 06:00-11:00 on the same bus
		Timetable tt = fleet.saveTimetable(new TimetableRequest(route.getRouteId(), standardBus.getBusId(),
				ahbeng.getDriverId(), LocalTime.of(8, 0), EnumSet.of(DayOfWeek.WEDNESDAY), TOMORROW, TOMORROW.plusDays(8)));
		GenerationResult result = fleet.generateTimetable(tt.getTimetableId(), null, null);
		assertEquals(1, result.created().size()); // Wed 13 Jan
		assertTrue(result.skipped().get(0).reasons().get(0).startsWith("Time clash: bus PKN88"));
	}

	@Test
	void duplicateTimetableIsRejected() throws Exception {
		Timetable tt = fleet.saveTimetable(new TimetableRequest(route.getRouteId(), standardBus.getBusId(),
				ahbeng.getDriverId(), LocalTime.of(9, 0), EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
				TOMORROW, TOMORROW.plusDays(20)));
		// same route and time, one shared day (FRI), overlapping dates, even with another bus and driver
		FleetException e = assertThrows(FleetException.class, () -> fleet.saveTimetable(new TimetableRequest(
				route.getRouteId(), vipBus.getBusId(), ahmad.getDriverId(), LocalTime.of(9, 0),
				EnumSet.of(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), TOMORROW.plusDays(10), TOMORROW.plusDays(30))));
		assertTrue(e.getMessage().startsWith("Timetable #" + tt.getTimetableId() + " already runs"));

		// a different time, different days, or a deactivated timetable are all fine
		fleet.saveTimetable(new TimetableRequest(route.getRouteId(), vipBus.getBusId(), ahmad.getDriverId(),
				LocalTime.of(15, 0), EnumSet.of(DayOfWeek.FRIDAY), TOMORROW, TOMORROW.plusDays(20)));
		fleet.saveTimetable(new TimetableRequest(route.getRouteId(), vipBus.getBusId(), ahmad.getDriverId(),
				LocalTime.of(9, 0), EnumSet.of(DayOfWeek.WEDNESDAY), TOMORROW, TOMORROW.plusDays(20)));
		fleet.deactivateTimetable(tt.getTimetableId());
		fleet.saveTimetable(new TimetableRequest(route.getRouteId(), standardBus.getBusId(), ahbeng.getDriverId(),
				LocalTime.of(9, 0), EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), TOMORROW, TOMORROW.plusDays(20)));
		assertEquals(4, fleet.listTimetables().size());
	}

	// ---------------- delay / cancel and notifications ----------------

	@Test
	void delayShiftsTheTripAndNotifiesBookedPassengersThroughModule5() throws Exception {
		Trip trip = schedule(vipBus, ahmad, tomorrowAt(8));
		List<String> sent = new ArrayList<>();
		fleet.bindPassengerProvider(t -> List.of(new AffectedPassenger(7L, "Mei Ling", "0198765432")));
		// a proxy, so this test does not have to list every method Module 5 adds to its interface
		fleet.bindFeedbackService((FeedbackService) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { FeedbackService.class }, (proxy, method, args) -> {
					if (method.getName().equals("notify") && args != null && args.length == 3) {
						sent.add(args[0] + " " + args[1] + " " + args[2]);
					}
					return null;
				}));

		TripDisruption result = fleet.delayTrip(trip.getTripId(), 30, "Heavy traffic");
		Trip delayed = result.trip();
		assertEquals(TripStatus.DELAYED, delayed.getStatus());
		assertEquals(tomorrowAt(8).plusMinutes(30), delayed.getDepartureTime());
		assertEquals(tomorrowAt(13).plusMinutes(30), delayed.getArrivalTime());
		assertEquals(tomorrowAt(8), delayed.getScheduledDepartureTime());
		assertEquals(1, result.passengersNotified());
		assertTrue(result.notificationServiceAvailable());
		assertEquals(1, sent.size());
		assertTrue(sent.get(0).startsWith("7 TRIP_DELAYED Trip #" + trip.getTripId()));
		assertTrue(sent.get(0).contains("now departs at 08:30 instead of 08:00"));
	}

	@Test
	void withoutModules3And5TheTripIsStillDelayedAndNobodyIsNotified() throws Exception {
		Trip trip = schedule(vipBus, ahmad, tomorrowAt(8));
		TripDisruption result = fleet.delayTrip(trip.getTripId(), 15, "Late driver");
		assertEquals(0, result.passengersNotified());
		assertFalse(result.notificationServiceAvailable());
		assertThrows(FleetException.class, () -> fleet.delayTrip(trip.getTripId(), 0, "x"), "minutes 1-720");
		assertThrows(FleetException.class, () -> fleet.delayTrip(trip.getTripId(), 10, " "), "reason required");
	}

	@Test
	void cancelledTripFreesItsBusAndCannotBeCancelledAgain() throws Exception {
		Trip trip = schedule(vipBus, ahmad, tomorrowAt(8));
		fleet.bindPassengerProvider(t -> List.of(new AffectedPassenger(7L, "Mei Ling", null)));
		TripDisruption result = fleet.cancelTrip(trip.getTripId(), "Bad weather");
		assertEquals(TripStatus.CANCELLED, result.trip().getStatus());
		assertEquals(1, result.passengersNotified());
		assertFalse(result.notificationServiceAvailable(), "Module 5 not installed: notices only logged");

		assertThrows(FleetException.class, () -> fleet.cancelTrip(trip.getTripId(), "again"));
		Trip replacement = schedule(vipBus, ahmad, tomorrowAt(9));
		assertEquals(TripStatus.SCHEDULED, replacement.getStatus());
	}

	@Test
	void tripMovesFromDepartedToCompleted() throws Exception {
		Trip trip = schedule(vipBus, ahmad, tomorrowAt(8));
		assertThrows(FleetException.class, () -> fleet.markCompleted(trip.getTripId()), "not departed yet");
		assertEquals(TripStatus.DEPARTED, fleet.markDeparted(trip.getTripId()).getStatus());
		assertEquals(TripStatus.COMPLETED, fleet.markCompleted(trip.getTripId()).getStatus());
		assertThrows(FleetException.class, () -> fleet.delayTrip(trip.getTripId(), 10, "too late"));
	}

	@Test
	void tripSeatMapUsesTheBusLayout() throws Exception {
		Trip trip = schedule(standardBus, ahbeng, tomorrowAt(8));
		assertEquals(44, fleet.getTripSeatMap(trip.getTripId()).totalSeats());
	}

	// ---------------- alerts ----------------

	@Test
	void alertsFlagExpiredAndSoonDueDocuments() throws Exception {
		fleet.recordCompliance(vipBus.getBusId(), new ComplianceDTO(NOW.toLocalDate().minusDays(2), null,
				NOW.toLocalDate().plusDays(10)));
		List<FleetAlert> alerts = fleet.flagExpiringDocuments(30);
		assertEquals(2, alerts.size());
		assertEquals("ROAD_TAX", alerts.get(0).item());
		assertEquals("EXPIRED", alerts.get(0).severity());
		assertEquals("SERVICE", alerts.get(1).item());
		assertEquals("DUE_SOON", alerts.get(1).severity());
		assertEquals(10, alerts.get(1).daysLeft());
		assertTrue(fleet.flagExpiringDocuments(-5).size() == 2, "negative = configured window");
	}

	@Test
	void unknownIdsGiveClearMessages() {
		FleetException e = assertThrows(FleetException.class, () -> fleet.getTrip(999L));
		assertEquals("Trip #999 does not exist", e.getMessage());
		assertNull(assertThrows(FleetException.class, () -> fleet.getBus(null)).getCause());
	}

	/** DatabaseService backed by an in-memory H2 database in MySQL mode. */
	static final class H2Database implements DatabaseService {

		private final String url;

		H2Database(String name) {
			this.url = "jdbc:h2:mem:" + name + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
		}

		@Override
		public Connection getConnection() throws SQLException {
			return DriverManager.getConnection(url);
		}

		@Override
		public Statement createStatement() throws SQLException {
			return getConnection().createStatement();
		}

		@Override
		public ResultSet executeQuery(String sql) throws SQLException {
			throw new UnsupportedOperationException();
		}

		@Override
		public int executeUpdate(String sql) throws SQLException {
			return execute(sql);
		}

		int execute(String sql) throws SQLException {
			try (Connection c = getConnection(); Statement s = c.createStatement()) {
				return s.executeUpdate(sql);
			}
		}
	}
}

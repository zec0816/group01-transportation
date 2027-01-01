package com.bookmybus.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.bookmybus.api.dto.AffectedPassenger;
import com.bookmybus.api.dto.ComplaintRequest;
import com.bookmybus.api.dto.DriverScore;
import com.bookmybus.api.dto.FeedbackRequest;
import com.bookmybus.api.dto.OperationsDashboard;
import com.bookmybus.api.dto.PaymentSummary;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.ComplaintCategory;
import com.bookmybus.api.model.ComplaintStatus;
import com.bookmybus.api.model.ComplaintTicket;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.Feedback;
import com.bookmybus.api.model.Notification;
import com.bookmybus.api.model.NotificationType;
import com.bookmybus.api.model.ReportFormat;
import com.bookmybus.api.model.Trip;
import com.bookmybus.api.model.TripStatus;
import com.bookmybus.api.service.DatabaseService;
import com.bookmybus.api.service.FleetService;
import com.bookmybus.feedback.internal.Settings;

/**
 * Module 5 tests: FeedbackServiceImpl against an in-memory H2 database in MySQL mode, with a fake
 * Module 2 and the clock frozen at Monday 4 Jan 2027, 09:00 Malaysian time.
 */
class FeedbackServiceImplTest {

	private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");
	private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 9, 0);
	private static final LocalDate TODAY = NOW.toLocalDate();
	private static final AtomicInteger DB_COUNTER = new AtomicInteger();
	private static final long SITI = 7L;
	private static final long RAJU = 8L;

	private final Map<Long, Trip> trips = new LinkedHashMap<>();
	private final Map<Long, Driver> drivers = new LinkedHashMap<>();
	private final Set<String> boarded = new HashSet<>();
	private FeedbackServiceImpl service;

	@BeforeEach
	void setUp() throws Exception {
		drivers.put(1L, driver(1, "Ahmad Faiz"));
		drivers.put(2L, driver(2, "Tan Ah Beng"));
		trip(1, 1, NOW.minusDays(1), TripStatus.COMPLETED, 0, 40, 10);
		trip(2, 1, NOW.plusHours(20), TripStatus.SCHEDULED, 0, 40, 30);
		boarded.add(SITI + "/1");
		boarded.add(RAJU + "/1");
		service = service(true);
	}

	private FeedbackServiceImpl service(boolean requireBoardingCheck) throws Exception {
		Clock clock = Clock.fixed(NOW.atZone(MALAYSIA).toInstant(), MALAYSIA);
		FeedbackServiceImpl created = new FeedbackServiceImpl(new H2Database("feedback" + DB_COUNTER.incrementAndGet()),
				fakeFleet(), new Settings(requireBoardingCheck, 24, 15, 90, 70, 15, 3, clock));
		created.bindBoardingProvider((userId, tripId) -> boarded.contains(userId + "/" + tripId));
		return created;
	}

	private static FeedbackRequest review(Integer driver, Integer service, Integer overall, String comments) {
		return new FeedbackRequest(driver, service, overall, comments);
	}

	// ---------------- UC-25 submit feedback ----------------

	@Test
	void passengerReviewsABoardedTripAndTheDriverIsRecorded() throws Exception {
		Feedback saved = service.submitFeedback(SITI, 1L, review(9, 8, 10, "  Smooth ride  "));
		assertEquals(1L, saved.driverId());
		assertEquals("Smooth ride", saved.comments());
		assertEquals(NOW, saved.createdAt());
		assertFalse(saved.isAnswered());
	}

	@Test
	void passengerWhoDidNotBoardIsRefused() {
		FeedbackException e = assertThrows(FeedbackException.class,
				() -> service.submitFeedback(99L, 1L, review(9, 9, 9, null)));
		assertTrue(e.getMessage().contains("did not board"));
	}

	@Test
	void tripThatHasNotDepartedCannotBeReviewed() {
		boarded.add(SITI + "/2");
		assertThrows(FeedbackException.class, () -> service.submitFeedback(SITI, 2L, review(9, 9, 9, null)));
	}

	@Test
	void unknownTripIsRefused() {
		assertThrows(FeedbackException.class, () -> service.submitFeedback(SITI, 404L, review(9, 9, 9, null)));
	}

	@Test
	void reviewIsRefusedWhenBoardingCannotBeCheckedUnlessTheCheckIsOff() throws Exception {
		service.unbindBoardingProvider(null); // not the bound one: nothing changes
		service.bindBoardingProvider(null);
		assertThrows(FeedbackException.class, () -> service.submitFeedback(SITI, 1L, review(9, 9, 9, null)));

		FeedbackServiceImpl relaxed = service(false);
		relaxed.bindBoardingProvider(null);
		assertNotNull(relaxed.submitFeedback(SITI, 1L, review(9, 9, 9, null)));
	}

	@Test
	void oneReviewPerTripButManyPerPassenger() throws Exception {
		service.submitFeedback(SITI, 1L, review(9, 9, 9, null));
		assertThrows(FeedbackException.class, () -> service.submitFeedback(SITI, 1L, review(1, 1, 1, null)));

		trip(3, 2, NOW.minusDays(2), TripStatus.COMPLETED, 0, 40, 10);
		boarded.add(SITI + "/3");
		service.submitFeedback(SITI, 3L, review(7, 7, 7, null));
		assertEquals(2, service.listFeedback(SITI, null, null, false).size());
		assertEquals(1, service.listFeedback(null, null, 2L, false).size());
	}

	@ParameterizedTest
	@ValueSource(ints = { -1, 0, 11 })
	void ratingsOutsideOneToTenAreRefused(int rating) {
		assertThrows(FeedbackException.class, () -> service.submitFeedback(SITI, 1L, review(rating, 5, 5, null)));
		assertThrows(FeedbackException.class, () -> service.submitFeedback(SITI, 1L, review(5, 5, rating, null)));
	}

	@Test
	void ratingsOfOneAndTenAreAccepted() throws Exception {
		assertEquals(1, service.submitFeedback(SITI, 1L, review(1, 10, 1, null)).driverRating());
	}

	@Test
	void onlyTheAuthorCanEditAndUnsentFieldsAreKept() throws Exception {
		Long id = service.submitFeedback(SITI, 1L, review(9, 8, 7, "Good")).feedbackId();
		assertThrows(FeedbackException.class, () -> service.editFeedback(id, RAJU, review(1, 1, 1, "Bad")));
		assertThrows(FeedbackException.class, () -> service.editFeedback(id, SITI, review(null, null, 11, null)));

		Feedback edited = service.editFeedback(id, SITI, review(null, null, 10, null));
		assertEquals(List.of(9, 8, 10), List.of(edited.driverRating(), edited.serviceRating(), edited.overallRating()));
		assertEquals("Good", edited.comments());
		assertEquals(NOW, edited.updatedAt());
	}

	// ---------------- UC-27 respond to feedback ----------------

	@Test
	void replyIsSavedAndTheAuthorIsNotified() throws Exception {
		Long id = service.submitFeedback(SITI, 1L, review(3, 3, 3, "Late")).feedbackId();
		assertEquals(1, service.listFeedback(null, null, null, true).size());
		assertThrows(FeedbackException.class, () -> service.replyToFeedback(id, "  "));
		assertThrows(FeedbackException.class, () -> service.replyToFeedback(404L, "Sorry"));

		assertEquals("Sorry", service.replyToFeedback(id, "Sorry").reply());
		assertTrue(service.listFeedback(null, null, null, true).isEmpty());
		assertEquals(NotificationType.FEEDBACK_REPLY, service.listNotifications(SITI, true).get(0).type());
	}

	// ---------------- UC-26 driver performance ----------------

	@Test
	void scoreCombinesRatingsAndPunctuality() throws Exception {
		trip(3, 1, NOW.minusDays(2), TripStatus.COMPLETED, 16, 40, 10); // late: over the 15-minute threshold
		trip(4, 1, NOW.minusDays(3), TripStatus.COMPLETED, 15, 40, 10); // still on time
		trip(5, 1, NOW.minusDays(4), TripStatus.CANCELLED, 0, 40, 40); // does not count
		service.submitFeedback(SITI, 1L, review(9, 5, 5, null));
		service.submitFeedback(RAJU, 1L, review(7, 5, 5, null));

		DriverScore score = service.getDriverScore(1L);
		assertEquals(8.0, score.averageRating());
		assertEquals(3, score.tripsRun());
		assertEquals(76, score.score()); // 0.7 x 80 + 0.3 x 66.67
		assertTrue(score.provisional());
	}

	@Test
	void driverWithoutDataHasNoScoreAndRanksLast() throws Exception {
		service.submitFeedback(SITI, 1L, review(4, 5, 5, null));
		List<DriverScore> ranking = service.rankDrivers();
		assertEquals(List.of(1L, 2L), ranking.stream().map(DriverScore::driverId).toList());
		assertNull(ranking.get(1).score());
		assertThrows(FeedbackException.class, () -> service.getDriverScore(404L));
	}

	// ---------------- UC-28 complaint tickets ----------------

	private ComplaintTicket lodge() throws FeedbackException {
		return service.lodgeComplaint(
				new ComplaintRequest(SITI, 1L, ComplaintCategory.BUS_CONDITION, "Cold", "Aircond too cold"));
	}

	@Test
	void complaintFollowsItsWorkflowAndNotifiesThePassenger() throws Exception {
		Long id = lodge().ticketId();
		assertThrows(FeedbackException.class, () -> service.updateComplaint(id, ComplaintStatus.RESOLVED, "Fixed"),
				"cannot skip IN_PROGRESS");
		service.updateComplaint(id, ComplaintStatus.IN_PROGRESS, null);
		assertThrows(FeedbackException.class, () -> service.updateComplaint(id, ComplaintStatus.RESOLVED, " "),
				"resolving needs a note");
		service.updateComplaint(id, ComplaintStatus.RESOLVED, "Thermostat replaced");
		ComplaintTicket closed = service.updateComplaint(id, ComplaintStatus.CLOSED, null);

		assertEquals("Thermostat replaced", closed.staffNote(), "closing keeps the last note");
		assertEquals(3, service.listNotifications(SITI, true).size());
		assertThrows(FeedbackException.class, () -> service.updateComplaint(id, ComplaintStatus.IN_PROGRESS, null),
				"closed is final");
	}

	@Test
	void resolvedComplaintCanBeReopened() throws Exception {
		Long id = lodge().ticketId();
		service.updateComplaint(id, ComplaintStatus.IN_PROGRESS, null);
		service.updateComplaint(id, ComplaintStatus.RESOLVED, "Fixed");
		assertEquals(ComplaintStatus.IN_PROGRESS,
				service.updateComplaint(id, ComplaintStatus.IN_PROGRESS, "Still cold").status());
	}

	@Test
	void incompleteComplaintsAreRefusedAndListsAreFiltered() throws Exception {
		assertThrows(FeedbackException.class, () -> service
				.lodgeComplaint(new ComplaintRequest(SITI, null, ComplaintCategory.OTHER, " ", "Text")));
		assertThrows(FeedbackException.class, () -> service
				.lodgeComplaint(new ComplaintRequest(SITI, 404L, ComplaintCategory.OTHER, "Subject", "Text")));
		lodge();
		assertEquals(1, service.listComplaints(SITI, ComplaintStatus.OPEN).size());
		assertTrue(service.listComplaints(RAJU, null).isEmpty());
		assertTrue(service.listComplaints(null, ComplaintStatus.CLOSED).isEmpty());
	}

	// ---------------- UC-29 notification centre ----------------

	@Test
	void notificationsAreReadPerUser() throws Exception {
		service.notify(SITI, NotificationType.TRIP_DELAYED, "Delayed");
		service.notify(SITI, NotificationType.BOOKING_CONFIRMED, "Booked");
		service.notify(RAJU, NotificationType.TRIP_CANCELLED, "Cancelled");
		List<Notification> siti = service.listNotifications(SITI, false);
		assertEquals(List.of("Booked", "Delayed"), siti.stream().map(Notification::message).toList());

		Long first = siti.get(0).notificationId();
		assertThrows(FeedbackException.class, () -> service.markRead(RAJU, first), "not Raju's");
		assertEquals(1, service.markRead(SITI, first));
		assertEquals(1, service.listNotifications(SITI, true).size());
		assertEquals(1, service.markRead(SITI, null));
		assertTrue(service.listNotifications(SITI, true).isEmpty());
		assertEquals(1, service.listNotifications(RAJU, true).size());
		assertThrows(IllegalArgumentException.class, () -> service.notify(null, NotificationType.TRIP_DELAYED, "x"));
	}

	@Test
	void remindersGoOncePerPassengerToTripsWithin24Hours() throws Exception {
		assertEquals(0, service.sendDueReminders(), "no booking module yet");
		trip(3, 2, NOW.plusHours(25), TripStatus.SCHEDULED, 0, 40, 30);
		trip(4, 2, NOW.plusHours(3), TripStatus.CANCELLED, 0, 40, 30);
		trip(5, 2, NOW.plusHours(24), TripStatus.DELAYED, 30, 40, 30);
		service.bindPassengerProvider(t -> List.of(new AffectedPassenger(SITI, "Siti", "0123456789"),
				new AffectedPassenger(RAJU, "Raju", "0198765432")));
		assertEquals(4, service.sendDueReminders(), "trips 2 and 5, two passengers each");
		assertEquals(0, service.sendDueReminders(), "never twice");
		assertEquals(Set.of(2L, 5L), Set.copyOf(
				service.listNotifications(SITI, true).stream().map(Notification::tripId).toList()));
	}

	// ---------------- UC-30 operations dashboard ----------------

	@Test
	void dashboardCountsSeatsCancellationsAndRevenue() throws Exception {
		trip(3, 2, NOW.minusHours(2), TripStatus.CANCELLED, 0, 40, 20);
		trip(4, 2, NOW.minusDays(60), TripStatus.COMPLETED, 0, 40, 0); // outside the period
		service.submitFeedback(SITI, 1L, review(9, 9, 8, null));
		lodge();
		OperationsDashboard d = service.getDashboard(TODAY.minusDays(7), TODAY.plusDays(1));
		assertEquals(3, d.trips());
		assertEquals(33.3, d.cancellationRatePercent(), 0.05);
		assertEquals(40, d.seatsSold()); // 30 + 10, the cancelled trip is left out
		assertEquals(50.0, d.seatsFilledPercent());
		assertEquals(8.0, d.averageRating());
		assertEquals(1, d.unresolvedComplaints());
		assertEquals(1, d.routes().size());
		assertNull(d.payments(), "payment module not installed");

		service.bindPaymentProvider((from, to) -> new PaymentSummary(new BigDecimal("500.00"), new BigDecimal("45.50")));
		assertEquals(new BigDecimal("454.50"), service.getDashboard(TODAY, TODAY).payments().net());
	}

	@Test
	void emptyPeriodGivesZerosAndReversedPeriodIsRefused() throws Exception {
		OperationsDashboard d = service.getDashboard(TODAY.minusYears(1), TODAY.minusMonths(6));
		assertEquals(0.0, d.cancellationRatePercent());
		assertEquals(0.0, d.seatsFilledPercent());
		assertNull(d.averageRating());
		assertThrows(FeedbackException.class, () -> service.getDashboard(TODAY, TODAY.minusDays(1)));
	}

	@Test
	void reportIsExportedAsCsvAndPdf() throws Exception {
		trips.get(1L).setRouteTo("Penang, \"Sungai Nibong\"");
		String csv = new String(service.exportReport(TODAY.minusDays(7), TODAY, ReportFormat.CSV), StandardCharsets.UTF_8);
		assertTrue(csv.contains("Seats filled (%),75.0\r\n"), csv);
		assertTrue(csv.contains("\"Kuala Lumpur -> Penang, \"\"Sungai Nibong\"\"\",1,40,30,75.0"), csv);

		String pdf = new String(service.exportReport(TODAY.minusDays(7), TODAY, ReportFormat.PDF),
				StandardCharsets.ISO_8859_1);
		assertTrue(pdf.startsWith("%PDF-1.4"));
		assertTrue(pdf.endsWith("%%EOF\n"));
		int xref = Integer.parseInt(pdf.substring(pdf.lastIndexOf("startxref") + 10, pdf.lastIndexOf("%%EOF")).trim());
		assertTrue(pdf.startsWith("xref", xref), "the cross-reference offset is correct");
	}

	// ---------------- fakes ----------------

	private static Driver driver(long id, String name) {
		Driver driver = new Driver();
		driver.setDriverId(id);
		driver.setFullName(name);
		return driver;
	}

	private void trip(long id, long driverId, LocalDateTime departure, TripStatus status, int delay, int seats,
			int available) {
		Trip trip = new Trip();
		trip.setTripId(id);
		trip.setRouteFrom("Kuala Lumpur");
		trip.setRouteTo("Penang");
		trip.setPlateNumber("WXY1234");
		trip.setDriverId(driverId);
		trip.setServiceDate(departure.toLocalDate());
		trip.setDepartureTime(departure);
		trip.setStatus(status);
		trip.setDelayMinutes(delay);
		trip.setTotalSeats(seats);
		trip.setAvailableSeats(available);
		trips.put(id, trip);
	}

	/** Only the FleetService methods Module 5 uses. */
	private FleetService fakeFleet() {
		return (FleetService) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { FleetService.class },
				(proxy, method, args) -> switch (method.getName()) {
				case "getTrip" -> found(trips.get(args[0]), "Trip", args[0]);
				case "listTrips" -> List.copyOf(trips.values());
				case "getDriver" -> found(drivers.get(args[0]), "Driver", args[0]);
				case "listDrivers" -> List.copyOf(drivers.values());
				case "getDriverSchedule" -> trips.values().stream()
						.filter(t -> t.getDriverId().equals(args[0]) && t.getStatus() != TripStatus.CANCELLED
								&& !t.getServiceDate().isBefore((LocalDate) args[1])
								&& !t.getServiceDate().isAfter((LocalDate) args[2]))
						.toList();
				default -> throw new UnsupportedOperationException(method.getName());
				});
	}

	private static Object found(Object value, String what, Object id) throws FleetException {
		if (value == null) {
			throw new FleetException(what + " #" + id + " does not exist");
		}
		return value;
	}

	/** DatabaseService on an in-memory H2 database that lives as long as the test JVM. */
	private record H2Database(String name) implements DatabaseService {

		@Override
		public Connection getConnection() throws SQLException {
			return DriverManager.getConnection("jdbc:h2:mem:" + name + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
		}

		@Override
		public Statement createStatement() {
			throw new UnsupportedOperationException();
		}

		@Override
		public ResultSet executeQuery(String sql) {
			throw new UnsupportedOperationException();
		}

		@Override
		public int executeUpdate(String sql) {
			throw new UnsupportedOperationException();
		}
	}
}

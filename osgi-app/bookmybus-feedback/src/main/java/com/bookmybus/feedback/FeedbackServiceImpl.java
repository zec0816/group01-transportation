package com.bookmybus.feedback;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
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
import com.bookmybus.api.dto.ComplaintRequest;
import com.bookmybus.api.dto.DriverScore;
import com.bookmybus.api.dto.FeedbackRequest;
import com.bookmybus.api.dto.OperationsDashboard;
import com.bookmybus.api.dto.PaymentSummary;
import com.bookmybus.api.dto.RouteLoad;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.exception.FleetException;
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
import com.bookmybus.api.service.FeedbackService;
import com.bookmybus.api.service.FleetService;
import com.bookmybus.api.service.PaymentSummaryProvider;
import com.bookmybus.api.service.TripBoardingProvider;
import com.bookmybus.api.service.TripPassengerProvider;
import com.bookmybus.feedback.internal.ComplaintDao;
import com.bookmybus.feedback.internal.FeedbackDao;
import com.bookmybus.feedback.internal.NotificationDao;
import com.bookmybus.feedback.internal.ReportWriter;
import com.bookmybus.feedback.internal.Schema;
import com.bookmybus.feedback.internal.ScoreRules;
import com.bookmybus.feedback.internal.Settings;

/**
 * Module 5 - Feedback, Notifications & Operations Analytics (owner: Aqmal Iman Bin Asmadi Yusri).
 *
 * A Declarative Services component registered under {@link FeedbackService}. It requires
 * {@link DatabaseService} and {@link FleetService} (Module 2: trips and drivers), and uses three
 * services of other modules through optional, dynamic references:
 * <ul>
 * <li>{@link TripPassengerProvider} (Module 3) - whom to remind before departure;</li>
 * <li>{@link TripBoardingProvider} (Module 3) - who boarded, so who may review a trip;</li>
 * <li>{@link PaymentSummaryProvider} (Module 4) - revenue for the dashboard.</li>
 * </ul>
 * Settings come from Configuration Admin (PID com.bookmybus.feedback) and apply at runtime.
 */
@Component(service = FeedbackService.class, configurationPid = "com.bookmybus.feedback", immediate = true)
@Designate(ocd = FeedbackServiceImpl.Config.class)
public class FeedbackServiceImpl implements FeedbackService {

	@ObjectClassDefinition(name = "BookMyBus feedback and analytics", description = "Module 5 settings")
	public @interface Config {

		@AttributeDefinition(description = "Accept reviews only from passengers Module 3 reports as boarded")
		boolean requireBoardingCheck() default true;

		@AttributeDefinition(min = "1", description = "Hours before departure that a trip reminder is due")
		int reminderHoursBefore() default 24;

		@AttributeDefinition(min = "1", description = "Minutes between two runs of the reminder job")
		int reminderCheckMinutes() default 15;

		@AttributeDefinition(min = "1", description = "Days of reviews and trips a driver score covers")
		int scoreWindowDays() default 90;

		@AttributeDefinition(min = "0", max = "100", description = "Weight of passenger ratings in the driver score; punctuality gets the rest")
		int ratingWeightPercent() default 70;

		@AttributeDefinition(min = "0", description = "A trip delayed by at most this many minutes counts as on time")
		int onTimeThresholdMinutes() default 15;

		@AttributeDefinition(min = "1", description = "Below this many reviews a driver score is provisional")
		int minimumReviews() default 3;
	}

	private static final Logger LOG = LoggerFactory.getLogger(FeedbackServiceImpl.class);
	private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");
	private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");
	private static final int MAX_TEXT = 1000;
	private static final int MAX_SUBJECT = 150;

	@Reference
	private DatabaseService db;

	@Reference
	private FleetService fleet;

	private volatile TripPassengerProvider passengerProvider;
	private volatile TripBoardingProvider boardingProvider;
	private volatile PaymentSummaryProvider paymentProvider;
	private volatile Settings settings;
	private ScheduledExecutorService reminderJob;

	private final FeedbackDao feedbackDao = new FeedbackDao();
	private final NotificationDao notificationDao = new NotificationDao();
	private final ComplaintDao complaintDao = new ComplaintDao();

	/** Used by the OSGi runtime. */
	public FeedbackServiceImpl() {
	}

	/** Used by the tests, which supply their own services and clock. No reminder job is started. */
	FeedbackServiceImpl(DatabaseService db, FleetService fleet, Settings settings) throws FeedbackException {
		this.db = db;
		this.fleet = fleet;
		this.settings = settings;
		createTables();
	}

	// ---------------- component life cycle ----------------

	@Activate
	void activate(Config config) throws FeedbackException {
		settings = toSettings(config);
		createTables();
		startReminderJob();
		LOG.info("FeedbackService (Module 5) active: reminders {} h before departure, checked every {} min",
				settings.reminderHoursBefore(), settings.reminderCheckMinutes());
	}

	@Modified
	void modified(Config config) {
		settings = toSettings(config);
		stopReminderJob();
		startReminderJob();
		LOG.info("FeedbackService settings changed: {}", settings);
	}

	@Deactivate
	void deactivate() {
		stopReminderJob();
	}

	private static Settings toSettings(Config config) {
		return new Settings(config.requireBoardingCheck(), config.reminderHoursBefore(),
				config.reminderCheckMinutes(), config.scoreWindowDays(), config.ratingWeightPercent(),
				config.onTimeThresholdMinutes(), config.minimumReviews(), Clock.system(MALAYSIA));
	}

	private void createTables() throws FeedbackException {
		inTransaction(c -> {
			Schema.create(c);
			return null;
		});
	}

	private void startReminderJob() {
		reminderJob = Executors.newSingleThreadScheduledExecutor(task -> {
			Thread thread = new Thread(task, "bookmybus-trip-reminders");
			thread.setDaemon(true);
			return thread;
		});
		reminderJob.scheduleWithFixedDelay(() -> {
			try {
				sendDueReminders();
			} catch (FeedbackException | RuntimeException e) {
				LOG.warn("The reminder job failed; it will run again", e); // an exception here would end the schedule
			}
		}, 1, settings.reminderCheckMinutes(), TimeUnit.MINUTES);
	}

	private void stopReminderJob() {
		if (reminderJob != null) {
			reminderJob.shutdownNow();
			reminderJob = null;
		}
	}

	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC,
			policyOption = ReferencePolicyOption.GREEDY, unbind = "unbindPassengerProvider")
	void bindPassengerProvider(TripPassengerProvider provider) {
		passengerProvider = provider;
		LOG.info("TripPassengerProvider (Module 3) bound: trip reminders will reach booked passengers");
	}

	void unbindPassengerProvider(TripPassengerProvider provider) {
		if (passengerProvider == provider) {
			passengerProvider = null;
		}
	}

	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC,
			policyOption = ReferencePolicyOption.GREEDY, unbind = "unbindBoardingProvider")
	void bindBoardingProvider(TripBoardingProvider provider) {
		boardingProvider = provider;
		LOG.info("TripBoardingProvider (Module 3) bound: reviews are checked against boarding records");
	}

	void unbindBoardingProvider(TripBoardingProvider provider) {
		if (boardingProvider == provider) {
			boardingProvider = null;
		}
	}

	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC,
			policyOption = ReferencePolicyOption.GREEDY, unbind = "unbindPaymentProvider")
	void bindPaymentProvider(PaymentSummaryProvider provider) {
		paymentProvider = provider;
		LOG.info("PaymentSummaryProvider (Module 4) bound: the dashboard will show revenue");
	}

	void unbindPaymentProvider(PaymentSummaryProvider provider) {
		if (paymentProvider == provider) {
			paymentProvider = null;
		}
	}

	// ---------------- notification centre (UC-29) ----------------

	@Override
	public void notify(Long userId, NotificationType type, String msg) {
		if (userId == null || type == null || msg == null || msg.isBlank()) {
			throw new IllegalArgumentException("A notification needs a user, a type and a message");
		}
		try {
			inTransaction(c -> notificationDao.insert(c, userId, type, shorten(msg), null, now()));
		} catch (FeedbackException e) {
			// callers such as Module 2 have already saved their change and treat this as "could not notify"
			throw new IllegalStateException("Notification for user #" + userId + " was not saved", e);
		}
		logDelivery(userId, type, msg);
	}

	@Override
	public List<Notification> listNotifications(Long userId, boolean unreadOnly) throws FeedbackException {
		required(userId, "user id");
		return inTransaction(c -> notificationDao.findByUser(c, userId, unreadOnly));
	}

	@Override
	public int markRead(Long userId, Long notificationId) throws FeedbackException {
		required(userId, "user id");
		return inTransaction(c -> {
			if (notificationId != null && !notificationDao.belongsTo(c, notificationId, userId)) {
				throw new FeedbackException("User #" + userId + " has no notification #" + notificationId);
			}
			return notificationDao.markRead(c, userId, notificationId, now());
		});
	}

	@Override
	public int sendDueReminders() throws FeedbackException {
		TripPassengerProvider provider = passengerProvider; // read once: dynamic references can change at any time
		if (provider == null) {
			LOG.debug("No booking module (TripPassengerProvider) installed: no passengers to remind");
			return 0;
		}
		LocalDateTime now = now();
		LocalDateTime limit = now.plusHours(settings.reminderHoursBefore());
		int sent = 0;
		for (Trip trip : allTrips()) {
			if (trip.getStatus().isUpcoming() && trip.getDepartureTime().isAfter(now)
					&& !trip.getDepartureTime().isAfter(limit)) {
				for (AffectedPassenger passenger : provider.passengersOf(trip)) {
					sent += remind(passenger.userId(), trip) ? 1 : 0;
				}
			}
		}
		return sent;
	}

	/** Returns false when this user was already reminded of this trip. */
	private boolean remind(Long userId, Trip trip) throws FeedbackException {
		String message = "Reminder: trip #" + trip.getTripId() + " " + trip.getRouteName() + " departs on "
				+ DAY_TIME.format(trip.getDepartureTime()) + ", bus " + trip.getPlateNumber() + ".";
		boolean saved = inTransaction(c -> {
			if (notificationDao.alreadySent(c, userId, trip.getTripId(), NotificationType.TRIP_REMINDER)) {
				return false;
			}
			notificationDao.insert(c, userId, NotificationType.TRIP_REMINDER, message, trip.getTripId(), now());
			return true;
		});
		if (saved) {
			logDelivery(userId, NotificationType.TRIP_REMINDER, message);
		}
		return saved;
	}

	/** Stands in for email or SMS delivery. */
	private static void logDelivery(Long userId, NotificationType type, String message) {
		LOG.info("[NOTIFICATION] {} to user #{}: {}", type, userId, message);
	}

	// ---------------- feedback (UC-25, UC-27) ----------------

	@Override
	public Feedback submitFeedback(Long userId, Long tripId, FeedbackRequest request) throws FeedbackException {
		required(userId, "user id");
		required(tripId, "trip id");
		required(request, "review");
		int driverRating = rating(request.driverRating(), "Driver rating");
		int serviceRating = rating(request.serviceRating(), "Service rating");
		int overallRating = rating(request.overallRating(), "Overall rating");
		String comments = optionalText(request.comments(), "Comments");

		Trip trip = trip(tripId);
		if (trip.getStatus() != TripStatus.DEPARTED && trip.getStatus() != TripStatus.COMPLETED) {
			throw new FeedbackException("Trip #" + tripId + " is " + trip.getStatus()
					+ "; it can be reviewed only after it has departed");
		}
		requireBoarded(userId, tripId);
		return inTransaction(c -> {
			if (feedbackDao.exists(c, userId, tripId)) {
				throw new FeedbackException("User #" + userId + " has already reviewed trip #" + tripId
						+ "; edit that review instead");
			}
			long id = feedbackDao.insert(c, new Feedback(null, userId, tripId, trip.getDriverId(), driverRating,
					serviceRating, overallRating, comments, now(), null, null, null));
			return findFeedback(c, id);
		});
	}

	private void requireBoarded(Long userId, Long tripId) throws FeedbackException {
		if (!settings.requireBoardingCheck()) {
			return;
		}
		TripBoardingProvider provider = boardingProvider;
		if (provider == null) {
			throw new FeedbackException("Boarding records are not available (Module 3 is not installed),"
					+ " so this review cannot be accepted");
		}
		if (!provider.hasBoarded(userId, tripId)) {
			throw new FeedbackException("User #" + userId + " did not board trip #" + tripId
					+ "; only passengers who travelled can review it");
		}
	}

	@Override
	public Feedback editFeedback(Long feedbackId, Long userId, FeedbackRequest request) throws FeedbackException {
		required(feedbackId, "feedback id");
		required(request, "review");
		return inTransaction(c -> {
			Feedback old = findFeedback(c, feedbackId);
			if (!old.userId().equals(userId)) {
				throw new FeedbackException("Only the author can edit review #" + feedbackId);
			}
			feedbackDao.update(c, feedbackId,
					request.driverRating() == null ? old.driverRating() : rating(request.driverRating(), "Driver rating"),
					request.serviceRating() == null ? old.serviceRating()
							: rating(request.serviceRating(), "Service rating"),
					request.overallRating() == null ? old.overallRating()
							: rating(request.overallRating(), "Overall rating"),
					request.comments() == null ? old.comments() : optionalText(request.comments(), "Comments"), now());
			return findFeedback(c, feedbackId);
		});
	}

	@Override
	public List<Feedback> listFeedback(Long userId, Long tripId, Long driverId, boolean unansweredOnly)
			throws FeedbackException {
		return inTransaction(c -> feedbackDao.findAll(c, userId, tripId, driverId, unansweredOnly));
	}

	@Override
	public Feedback replyToFeedback(Long feedbackId, String reply) throws FeedbackException {
		required(feedbackId, "feedback id");
		String text = text(reply, "A reply", MAX_TEXT);
		Feedback answered = inTransaction(c -> {
			findFeedback(c, feedbackId); // refuses an unknown review
			feedbackDao.reply(c, feedbackId, text, now());
			return findFeedback(c, feedbackId);
		});
		tell(answered.userId(), NotificationType.FEEDBACK_REPLY,
				"The operator replied to your review of trip #" + answered.tripId() + ": " + text);
		return answered;
	}

	// ---------------- driver performance (UC-26) ----------------

	@Override
	public DriverScore getDriverScore(Long driverId) throws FeedbackException {
		required(driverId, "driver id");
		try {
			return score(fleet.getDriver(driverId));
		} catch (FleetException e) {
			throw new FeedbackException(e.getMessage(), e);
		}
	}

	@Override
	public List<DriverScore> rankDrivers() throws FeedbackException {
		try {
			List<DriverScore> scores = new ArrayList<>();
			for (Driver driver : fleet.listDrivers()) {
				scores.add(score(driver));
			}
			scores.sort(Comparator.comparing(DriverScore::score, Comparator.nullsLast(Comparator.reverseOrder()))
					.thenComparing(DriverScore::driverName));
			return scores;
		} catch (FleetException e) {
			throw new FeedbackException(e.getMessage(), e);
		}
	}

	private DriverScore score(Driver driver) throws FeedbackException, FleetException {
		LocalDate today = now().toLocalDate();
		LocalDate from = today.minusDays(settings.scoreWindowDays());
		FeedbackDao.Rating rating = inTransaction(
				c -> feedbackDao.driverRating(c, driver.getDriverId(), from.atStartOfDay()));
		return ScoreRules.score(driver, rating, fleet.getDriverSchedule(driver.getDriverId(), from, today), settings);
	}

	// ---------------- complaint tickets (UC-28) ----------------

	@Override
	public ComplaintTicket lodgeComplaint(ComplaintRequest request) throws FeedbackException {
		required(request, "complaint");
		required(request.userId(), "user id");
		required(request.category(), "category");
		text(request.subject(), "A subject", MAX_SUBJECT);
		text(request.description(), "A description", MAX_TEXT);
		if (request.tripId() != null) {
			trip(request.tripId()); // refuses an unknown trip
		}
		return inTransaction(c -> findComplaint(c, complaintDao.insert(c, request, now())));
	}

	@Override
	public ComplaintTicket getComplaint(Long ticketId) throws FeedbackException {
		required(ticketId, "ticket id");
		return inTransaction(c -> findComplaint(c, ticketId));
	}

	@Override
	public List<ComplaintTicket> listComplaints(Long userId, ComplaintStatus status) throws FeedbackException {
		return inTransaction(c -> complaintDao.findAll(c, userId, status));
	}

	@Override
	public ComplaintTicket updateComplaint(Long ticketId, ComplaintStatus status, String note)
			throws FeedbackException {
		required(ticketId, "ticket id");
		required(status, "status");
		String newNote = optionalText(note, "A note");
		if (status == ComplaintStatus.RESOLVED && newNote == null) {
			throw new FeedbackException("A note is required when resolving a complaint, so the passenger knows the outcome");
		}
		ComplaintTicket updated = inTransaction(c -> {
			ComplaintTicket ticket = findComplaint(c, ticketId);
			if (!ticket.status().canMoveTo(status)) {
				throw new FeedbackException("Complaint #" + ticketId + " is " + ticket.status() + " and cannot become "
						+ status);
			}
			complaintDao.update(c, ticketId, status, newNote == null ? ticket.staffNote() : newNote, now());
			return findComplaint(c, ticketId);
		});
		tell(updated.userId(), NotificationType.COMPLAINT_UPDATE, "Your complaint #" + ticketId + " (" + updated.subject()
				+ ") is now " + status.name().replace('_', ' ') + (newNote == null ? "." : ": " + newNote));
		return updated;
	}

	// ---------------- operations dashboard (UC-30) ----------------

	@Override
	public OperationsDashboard getDashboard(LocalDate from, LocalDate to) throws FeedbackException {
		required(from, "start date");
		required(to, "end date");
		if (to.isBefore(from)) {
			throw new FeedbackException("The end date " + to + " is before the start date " + from);
		}
		int trips = 0;
		int cancelled = 0;
		int delayed = 0;
		int offered = 0;
		int sold = 0;
		Map<String, RouteLoad> routes = new TreeMap<>();
		for (Trip trip : allTrips()) {
			if (trip.getServiceDate().isBefore(from) || trip.getServiceDate().isAfter(to)) {
				continue;
			}
			trips++;
			if (trip.getStatus() == TripStatus.CANCELLED) {
				cancelled++;
				continue;
			}
			delayed += trip.getDelayMinutes() > 0 ? 1 : 0;
			offered += trip.getTotalSeats();
			sold += trip.getBookedSeats();
			routes.merge(trip.getRouteName(),
					new RouteLoad(trip.getRouteName(), 1, trip.getTotalSeats(), trip.getBookedSeats()),
					(a, b) -> new RouteLoad(a.route(), a.trips() + b.trips(), a.seatsOffered() + b.seatsOffered(),
							a.seatsSold() + b.seatsSold()));
		}
		PaymentSummaryProvider provider = paymentProvider;
		PaymentSummary payments = provider == null ? null : provider.summarise(from, to);

		FeedbackDao.Rating rating = inTransaction(
				c -> feedbackDao.overallRating(c, from.atStartOfDay(), to.plusDays(1).atStartOfDay()));
		int unresolved = inTransaction(complaintDao::countUnresolved);
		return new OperationsDashboard(from, to, trips, cancelled, delayed, offered, sold, payments, rating.reviews(),
				rating.average(), unresolved, List.copyOf(routes.values()));
	}

	@Override
	public byte[] exportReport(LocalDate from, LocalDate to, ReportFormat format) throws FeedbackException {
		required(format, "report format");
		OperationsDashboard dashboard = getDashboard(from, to);
		return format == ReportFormat.CSV ? ReportWriter.csv(dashboard) : ReportWriter.pdf(dashboard);
	}

	// ---------------- helpers ----------------

	/** Notifies a user about a change that is already saved; a failure is logged, not passed on. */
	private void tell(Long userId, NotificationType type, String message) {
		try {
			notify(userId, type, message);
		} catch (RuntimeException e) {
			LOG.warn("Could not notify user #{}", userId, e);
		}
	}

	private Trip trip(Long tripId) throws FeedbackException {
		try {
			return fleet.getTrip(tripId);
		} catch (FleetException e) {
			throw new FeedbackException(e.getMessage(), e);
		}
	}

	private List<Trip> allTrips() throws FeedbackException {
		try {
			return fleet.listTrips(null, null, null);
		} catch (FleetException e) {
			throw new FeedbackException(e.getMessage(), e);
		}
	}

	private Feedback findFeedback(Connection c, Long id) throws SQLException, FeedbackException {
		return feedbackDao.find(c, id).orElseThrow(() -> new FeedbackException("Review #" + id + " does not exist"));
	}

	private ComplaintTicket findComplaint(Connection c, Long id) throws SQLException, FeedbackException {
		return complaintDao.find(c, id)
				.orElseThrow(() -> new FeedbackException("Complaint #" + id + " does not exist"));
	}

	private static void required(Object value, String name) throws FeedbackException {
		if (value == null) {
			throw new FeedbackException("The " + name + " is missing");
		}
	}

	private static int rating(Integer value, String name) throws FeedbackException {
		if (value == null || value < 1 || value > 10) {
			throw new FeedbackException(name + " must be between 1 and 10");
		}
		return value;
	}

	private static String text(String value, String name, int max) throws FeedbackException {
		if (value == null || value.isBlank()) {
			throw new FeedbackException(name + " is required");
		}
		String trimmed = value.trim();
		if (trimmed.length() > max) {
			throw new FeedbackException(name + " can have at most " + max + " characters");
		}
		return trimmed;
	}

	/** Null or blank becomes null. */
	private static String optionalText(String value, String name) throws FeedbackException {
		return value == null || value.isBlank() ? null : text(value, name, MAX_TEXT);
	}

	private static String shorten(String message) {
		return message.length() <= MAX_TEXT ? message : message.substring(0, MAX_TEXT - 3) + "...";
	}

	private LocalDateTime now() {
		return LocalDateTime.now(settings.clock()).truncatedTo(ChronoUnit.SECONDS);
	}

	@FunctionalInterface
	private interface Work<T> {
		T run(Connection c) throws SQLException, FeedbackException;
	}

	private <T> T inTransaction(Work<T> work) throws FeedbackException {
		try (Connection c = db.getConnection()) {
			c.setAutoCommit(false);
			try {
				T result = work.run(c);
				c.commit();
				return result;
			} catch (SQLException | FeedbackException | RuntimeException e) {
				c.rollback();
				throw e;
			}
		} catch (SQLException e) {
			LOG.error("Database error in FeedbackService", e);
			throw new FeedbackException("Database error: " + e.getMessage(), e);
		}
	}
}

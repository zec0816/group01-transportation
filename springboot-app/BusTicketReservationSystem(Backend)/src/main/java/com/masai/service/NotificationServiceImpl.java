package com.masai.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.config.FeedbackProperties;
import com.masai.dto.AffectedPassenger;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Notification;
import com.masai.model.NotificationType;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.repository.NotificationRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional(rollbackFor = Exception.class)
public class NotificationServiceImpl implements NotificationService {

	private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);
	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");
	private static final int MAX_MESSAGE = 1000;

	private final NotificationRepo notificationRepo;
	private final TripRepo tripRepo;
	private final TripPassengerProvider passengerProvider;
	private final PassengerGuard passengerGuard;
	private final AccessGuard accessGuard;
	private final FeedbackProperties properties;
	private final Clock clock;

	public NotificationServiceImpl(NotificationRepo notificationRepo, TripRepo tripRepo,
			TripPassengerProvider passengerProvider, PassengerGuard passengerGuard, AccessGuard accessGuard,
			FeedbackProperties properties, Clock clock) {
		this.notificationRepo = notificationRepo;
		this.tripRepo = tripRepo;
		this.passengerProvider = passengerProvider;
		this.passengerGuard = passengerGuard;
		this.accessGuard = accessGuard;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public void send(Integer userId, NotificationType type, String message) {
		save(userId, type, message, null);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Notification> myNotifications(boolean unreadOnly, String key) throws UserException {
		Integer userId = passengerGuard.requirePassenger(key, "view notifications").getUserLoginId();
		return unreadOnly ? notificationRepo.findByUserIdAndReadAtIsNullOrderByCreatedAtDescNotificationIdDesc(userId)
				: notificationRepo.findByUserIdOrderByCreatedAtDescNotificationIdDesc(userId);
	}

	@Override
	public Notification markRead(Integer notificationId, String key) throws FeedbackException, UserException {
		Integer userId = passengerGuard.requirePassenger(key, "view notifications").getUserLoginId();
		// another user's notification gets the same answer as one that does not exist
		Notification notification = notificationRepo.findById(notificationId).filter(n -> n.getUserId().equals(userId))
				.orElseThrow(() -> new FeedbackException("You have no notification with id " + notificationId));
		if (notification.getReadAt() == null) {
			notification.setReadAt(now());
		}
		return notificationRepo.save(notification);
	}

	@Override
	public int markAllRead(String key) throws UserException {
		Integer userId = passengerGuard.requirePassenger(key, "view notifications").getUserLoginId();
		List<Notification> unread = notificationRepo
				.findByUserIdAndReadAtIsNullOrderByCreatedAtDescNotificationIdDesc(userId);
		unread.forEach(n -> n.setReadAt(now()));
		notificationRepo.saveAll(unread);
		return unread.size();
	}

	@Override
	public int sendDueReminders() {
		LocalDateTime now = now();
		int sent = 0;
		for (Trip trip : tripRepo.findByStatusInAndDepartureTimeBetweenOrderByDepartureTime(TripStatus.UPCOMING, now,
				now.plusHours(properties.getReminderHoursBefore()))) {
			for (AffectedPassenger passenger : passengerProvider.passengersOf(trip)) {
				if (!notificationRepo.existsByUserIdAndReminderTripId(passenger.userId(), trip.getTripId())) {
					save(passenger.userId(), NotificationType.TRIP_REMINDER, "Reminder: trip #" + trip.getTripId() + " "
							+ trip.getRoute().getRouteFrom() + " to " + trip.getRoute().getRouteTo() + " departs on "
							+ FMT.format(trip.getDepartureTime()) + ", bus " + trip.getBus().getPlateNumber() + ".",
							trip.getTripId());
					sent++;
				}
			}
		}
		return sent;
	}

	@Override
	public int sendDueReminders(String key) throws UserException {
		accessGuard.requireStaff(key, "send reminders");
		return sendDueReminders();
	}

	private void save(Integer userId, NotificationType type, String message, Integer reminderTripId) {
		String text = message.length() <= MAX_MESSAGE ? message : message.substring(0, MAX_MESSAGE - 3) + "...";
		notificationRepo.save(new Notification(userId, type, text, reminderTripId, now()));
		log.info("[NOTIFICATION] {} to user #{}: {}", type, userId, text);
	}

	private LocalDateTime now() {
		return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
	}
}

package com.masai.event;

import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.masai.dto.AffectedPassenger;
import com.masai.model.NotificationType;
import com.masai.service.NotificationService;

/**
 * Module 5 - turns events of other modules into notifications. It replaces Module 2's
 * {@link SimulatedTripDisruptionNotifier}, which is switched off in application.properties.
 *
 * AFTER_COMMIT: passengers are only told once the change is really saved. That transaction is over
 * by then, so the notifications are saved in a new one (REQUIRES_NEW).
 */
@Component
public class PassengerNotificationListener {

	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

	private final NotificationService notificationService;

	public PassengerNotificationListener(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void onTripDisruption(TripDisruptionEvent event) {
		boolean delayed = event.type() == TripDisruptionEvent.Type.DELAYED;
		String trip = "trip #" + event.tripId() + " " + event.routeFrom() + " to " + event.routeTo() + " on "
				+ FMT.format(event.scheduledDepartureTime());
		String message = delayed
				? "Your " + trip + " is delayed by " + event.delayMinutes() + " min. New departure: "
						+ FMT.format(event.newDepartureTime()) + ". Reason: " + event.reason()
				: "Your " + trip + " has been cancelled. Reason: " + event.reason();
		NotificationType type = delayed ? NotificationType.TRIP_DELAYED : NotificationType.TRIP_CANCELLED;
		for (AffectedPassenger passenger : event.passengers()) {
			notificationService.send(passenger.userId(), type, message);
		}
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void onBookingConfirmed(BookingConfirmedEvent event) {
		notificationService.send(event.userId(), NotificationType.BOOKING_CONFIRMED, event.message());
	}
}

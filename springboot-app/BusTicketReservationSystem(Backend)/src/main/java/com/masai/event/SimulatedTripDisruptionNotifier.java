package com.masai.event;

import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.masai.dto.AffectedPassenger;

/**
 * Module 2 - stand-in listener for {@link TripDisruptionEvent} until Module 5's
 * notification centre exists. It "sends" (logs) one message per passenger.
 *
 * AFTER_COMMIT: passengers are only told once the delay/cancel is really saved.
 * Switch it off with bookmybus.scheduling.simulated-notifications=false when
 * Module 5 provides the real listener.
 */
@Component
@ConditionalOnProperty(prefix = "bookmybus.scheduling", name = "simulated-notifications", havingValue = "true",
		matchIfMissing = true)
public class SimulatedTripDisruptionNotifier {

	private static final Logger log = LoggerFactory.getLogger(SimulatedTripDisruptionNotifier.class);
	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void onTripDisruption(TripDisruptionEvent event) {
		String trip = "trip #" + event.tripId() + " " + event.routeFrom() + " -> " + event.routeTo() + " ("
				+ FMT.format(event.scheduledDepartureTime()) + ")";
		String message = event.type() == TripDisruptionEvent.Type.DELAYED
				? "Your " + trip + " is delayed by " + event.delayMinutes() + " min. New departure: "
						+ FMT.format(event.newDepartureTime()) + ". Reason: " + event.reason()
				: "Your " + trip + " has been CANCELLED. Reason: " + event.reason()
						+ ". Please rebook or request a refund.";

		log.info("[SIMULATED NOTIFICATION] {} {} -> {} passenger(s)", event.type(), trip, event.passengers().size());
		for (AffectedPassenger p : event.passengers()) {
			log.info("[SIMULATED NOTIFICATION] to {} <{}> / {}: {}", p.name(), p.email(), p.contact(), message);
		}
	}
}

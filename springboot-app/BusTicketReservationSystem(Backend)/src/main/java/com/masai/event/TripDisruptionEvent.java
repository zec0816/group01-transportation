package com.masai.event;

import java.time.LocalDateTime;
import java.util.List;

import com.masai.dto.AffectedPassenger;

/**
 * Module 2 -> Module 5 contract: published when an operator delays or cancels a trip.
 *
 * Module 2 does not send notifications itself; it publishes this Spring
 * application event and any listener (Module 5's notification centre, or the
 * simulated notifier in this module) reacts to it. Publisher and listeners do
 * not know about each other, which keeps the two modules loosely coupled.
 */
public record TripDisruptionEvent(
		Type type,
		Integer tripId,
		String routeFrom,
		String routeTo,
		String plateNumber,
		LocalDateTime scheduledDepartureTime,
		LocalDateTime newDepartureTime,
		int delayMinutes,
		String reason,
		List<AffectedPassenger> passengers,
		LocalDateTime occurredAt) {

	public enum Type {
		DELAYED,
		CANCELLED
	}
}

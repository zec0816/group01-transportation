package com.bookmybus.api.dto;

import java.io.Serializable;
import java.util.List;

import com.bookmybus.api.model.Trip;

/**
 * Result of delaying or cancelling a trip: the updated trip and the passengers told about it.
 * notificationServiceAvailable is false when no notification module (Module 5) is installed;
 * the notices were then only logged.
 */
public record TripDisruption(Trip trip, List<AffectedPassenger> passengers,
		boolean notificationServiceAvailable) implements Serializable {

	public int passengersNotified() {
		return passengers.size();
	}
}

package com.masai.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Module 2 - status of a dated trip.
 * SCHEDULED -> DELAYED -> DEPARTED -> COMPLETED, or SCHEDULED/DELAYED -> CANCELLED.
 */
public enum TripStatus {
	SCHEDULED,
	DELAYED,
	DEPARTED,
	COMPLETED,
	CANCELLED;

	/** Statuses of a trip that has not left yet and can still be changed, booked, delayed or cancelled. */
	public static final Set<TripStatus> UPCOMING = EnumSet.of(SCHEDULED, DELAYED);

	public boolean isUpcoming() {
		return UPCOMING.contains(this);
	}
}

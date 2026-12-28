package com.bookmybus.api.model;

/** Life cycle of a dated departure. SCHEDULED and DELAYED trips are still upcoming. */
public enum TripStatus {
	SCHEDULED, DELAYED, DEPARTED, COMPLETED, CANCELLED;

	public boolean isUpcoming() {
		return this == SCHEDULED || this == DELAYED;
	}
}

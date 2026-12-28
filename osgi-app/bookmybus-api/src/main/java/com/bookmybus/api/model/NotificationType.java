package com.bookmybus.api.model;

/**
 * Kinds of passenger notification (Module 5 owns notifications and may add more).
 * Module 2 sends TRIP_DELAYED and TRIP_CANCELLED.
 */
public enum NotificationType {
	TRIP_DELAYED, TRIP_CANCELLED
}

package com.bookmybus.api.model;

/**
 * Kinds of passenger notification (owned by Module 5).
 * Module 2 sends TRIP_DELAYED and TRIP_CANCELLED, Module 3 sends BOOKING_CONFIRMED;
 * Module 5 sends the rest itself.
 */
public enum NotificationType {
	TRIP_DELAYED, TRIP_CANCELLED, BOOKING_CONFIRMED, TRIP_REMINDER, FEEDBACK_REPLY, COMPLAINT_UPDATE
}

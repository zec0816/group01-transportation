package com.bookmybus.api.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Module 5 - a message in a passenger's notification centre. tripId is set only for trip reminders. */
public record Notification(Long notificationId, Long userId, NotificationType type, String message, Long tripId,
		LocalDateTime createdAt, LocalDateTime readAt) implements Serializable {

	public boolean isRead() {
		return readAt != null;
	}
}

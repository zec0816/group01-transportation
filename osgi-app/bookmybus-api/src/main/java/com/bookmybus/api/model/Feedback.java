package com.bookmybus.api.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Module 5 - one passenger's review of one trip. The driver is copied from the trip when
 * the review is written, so the score stays with the person who actually drove.
 */
public record Feedback(Long feedbackId, Long userId, Long tripId, Long driverId, int driverRating, int serviceRating,
		int overallRating, String comments, LocalDateTime createdAt, LocalDateTime updatedAt, String reply,
		LocalDateTime repliedAt) implements Serializable {

	public boolean isAnswered() {
		return reply != null;
	}
}

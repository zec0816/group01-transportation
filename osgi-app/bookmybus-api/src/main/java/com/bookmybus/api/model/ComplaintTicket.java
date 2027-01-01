package com.bookmybus.api.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Module 5 - a passenger's complaint and its progress. tripId is null when it is not about one trip. */
public record ComplaintTicket(Long ticketId, Long userId, Long tripId, ComplaintCategory category, String subject,
		String description, ComplaintStatus status, String staffNote, LocalDateTime createdAt,
		LocalDateTime updatedAt) implements Serializable {
}

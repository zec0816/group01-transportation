package com.bookmybus.api.dto;

import com.bookmybus.api.model.ComplaintCategory;

/** Module 5 - a complaint to lodge. tripId is optional. */
public record ComplaintRequest(Long userId, Long tripId, ComplaintCategory category, String subject,
		String description) {
}

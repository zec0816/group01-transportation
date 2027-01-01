package com.masai.dto;

import com.masai.model.ComplaintCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Module 5 - a complaint to lodge. tripId is optional. */
public record ComplaintRequest(
		Integer tripId,
		@NotNull(message = "category is mandatory") ComplaintCategory category,
		@NotBlank(message = "A subject is required") @Size(max = 150, message = "A subject can have at most 150 characters") String subject,
		@NotBlank(message = "A description is required") @Size(max = 1000, message = "A description can have at most 1000 characters") String description) {
}

package com.masai.dto;

import com.masai.model.ComplaintStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Module 5 - the next status of a complaint. A note is required when resolving. */
public record ComplaintUpdateRequest(
		@NotNull(message = "status is mandatory") ComplaintStatus status,
		@Size(max = 1000, message = "A note can have at most 1000 characters") String note) {
}

package com.masai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Module 5 - a new review of a trip. */
public record FeedbackRequest(
		@NotNull(message = "tripId is mandatory") Integer tripId,
		@NotNull(message = "Driver rating is mandatory") @Min(value = 1, message = "Driver rating must be between 1 and 10") @Max(value = 10, message = "Driver rating must be between 1 and 10") Integer driverRating,
		@NotNull(message = "Service rating is mandatory") @Min(value = 1, message = "Service rating must be between 1 and 10") @Max(value = 10, message = "Service rating must be between 1 and 10") Integer serviceRating,
		@NotNull(message = "Overall rating is mandatory") @Min(value = 1, message = "Overall rating must be between 1 and 10") @Max(value = 10, message = "Overall rating must be between 1 and 10") Integer overallRating,
		@Size(max = 1000, message = "Comments can have at most 1000 characters") String comments) {
}

package com.masai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Module 5 - changes to a review; a field that is left out keeps its old value. */
public record FeedbackUpdateRequest(
		@Min(value = 1, message = "Driver rating must be between 1 and 10") @Max(value = 10, message = "Driver rating must be between 1 and 10") Integer driverRating,
		@Min(value = 1, message = "Service rating must be between 1 and 10") @Max(value = 10, message = "Service rating must be between 1 and 10") Integer serviceRating,
		@Min(value = 1, message = "Overall rating must be between 1 and 10") @Max(value = 10, message = "Overall rating must be between 1 and 10") Integer overallRating,
		@Size(max = 1000, message = "Comments can have at most 1000 characters") String comments) {
}

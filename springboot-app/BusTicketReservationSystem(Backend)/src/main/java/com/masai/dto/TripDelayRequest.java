package com.masai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Module 2 - operator announces a delay (added to any earlier delay). */
public record TripDelayRequest(
		@NotNull(message = "minutes is mandatory")
		@Min(value = 1, message = "Delay must be at least 1 minute")
		@Max(value = 720, message = "Delay cannot exceed 720 minutes; cancel the trip instead") Integer minutes,
		@NotBlank(message = "A reason is mandatory so passengers can be told why") String reason) {
}

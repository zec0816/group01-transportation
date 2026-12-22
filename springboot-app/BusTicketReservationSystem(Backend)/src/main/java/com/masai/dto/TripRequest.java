package com.masai.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.NotNull;

/**
 * Module 2 - request to schedule a one-off trip.
 * arrivalTime is optional: when left out it is departureTime + route.durationMinutes.
 */
public record TripRequest(
		@NotNull(message = "routeId is mandatory") Integer routeId,
		@NotNull(message = "busId is mandatory") Integer busId,
		@NotNull(message = "driverId is mandatory") Integer driverId,
		@NotNull(message = "departureTime is mandatory") @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[:ss]") LocalDateTime departureTime,
		@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[:ss]") LocalDateTime arrivalTime) {
}

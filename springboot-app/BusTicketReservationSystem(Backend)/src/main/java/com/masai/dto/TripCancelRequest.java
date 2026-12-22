package com.masai.dto;

import jakarta.validation.constraints.NotBlank;

/** Module 2 - operator cancels a trip. */
public record TripCancelRequest(@NotBlank(message = "A reason is mandatory so passengers can be told why") String reason) {
}

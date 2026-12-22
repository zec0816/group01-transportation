package com.masai.dto;

/** Module 2 - reassign the bus and/or driver of a trip. Null keeps the current one. */
public record TripAssignmentRequest(Integer busId, Integer driverId) {
}

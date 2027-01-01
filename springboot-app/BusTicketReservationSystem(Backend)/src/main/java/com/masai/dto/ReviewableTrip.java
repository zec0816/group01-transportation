package com.masai.dto;

import java.time.LocalDateTime;

/** Module 5 - a trip the passenger boarded and has not reviewed yet. */
public record ReviewableTrip(Integer tripId, String route, LocalDateTime departureTime, String driverName) {
}

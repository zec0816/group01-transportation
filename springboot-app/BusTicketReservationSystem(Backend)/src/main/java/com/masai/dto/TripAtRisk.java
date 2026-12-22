package com.masai.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Module 2 - an upcoming trip whose bus or driver will not be allowed to operate it. */
public record TripAtRisk(Integer tripId, LocalDateTime departureTime, String route, Integer busId, String plateNumber,
		Integer driverId, String driverName, List<String> issues) {
}

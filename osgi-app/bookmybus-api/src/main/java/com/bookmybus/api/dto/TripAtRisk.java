package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/** An upcoming trip whose bus or driver can no longer run it, and why. */
public record TripAtRisk(Long tripId, LocalDateTime departureTime, String route, Long busId, String plateNumber,
		Long driverId, String driverName, List<String> issues) implements Serializable {
}

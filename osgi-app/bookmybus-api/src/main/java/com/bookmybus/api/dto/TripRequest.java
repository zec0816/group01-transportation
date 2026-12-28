package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Schedule one trip. A null arrivalTime is worked out from the route's travel time. */
public record TripRequest(Long routeId, Long busId, Long driverId, LocalDateTime departureTime,
		LocalDateTime arrivalTime) implements Serializable {
}

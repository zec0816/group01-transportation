package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/** A recurring departure: route, bus, driver, time of day, weekdays and validity period. */
public record TimetableRequest(Long routeId, Long busId, Long driverId, LocalTime departureTime,
		Set<DayOfWeek> operatingDays, LocalDate validFrom, LocalDate validTo) implements Serializable {
}

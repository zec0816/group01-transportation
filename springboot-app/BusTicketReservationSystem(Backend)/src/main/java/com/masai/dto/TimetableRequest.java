package com.masai.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Module 2 - create a recurring timetable, e.g. 08:00 every MONDAY..FRIDAY. */
public record TimetableRequest(
		@NotNull(message = "routeId is mandatory") Integer routeId,
		@NotNull(message = "busId is mandatory") Integer busId,
		@NotNull(message = "driverId is mandatory") Integer driverId,
		@NotNull(message = "departureTime is mandatory") @JsonFormat(pattern = "HH:mm[:ss]") LocalTime departureTime,
		@NotEmpty(message = "operatingDays is mandatory, e.g. [\"MONDAY\",\"FRIDAY\"]") Set<DayOfWeek> operatingDays,
		@NotNull(message = "validFrom is mandatory") LocalDate validFrom,
		@NotNull(message = "validTo is mandatory") LocalDate validTo) {
}

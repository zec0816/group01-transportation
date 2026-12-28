package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Report of one timetable generation run: the trips created and the dates skipped, with reasons. */
public record GenerationResult(Long timetableId, LocalDate from, LocalDate to, List<CreatedTrip> created,
		List<SkippedDate> skipped) implements Serializable {

	public record CreatedTrip(Long tripId, LocalDateTime departureTime, LocalDateTime arrivalTime)
			implements Serializable {
	}

	public record SkippedDate(LocalDate date, List<String> reasons) implements Serializable {
	}
}

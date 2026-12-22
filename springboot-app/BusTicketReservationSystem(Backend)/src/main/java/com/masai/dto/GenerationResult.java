package com.masai.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Module 2 - outcome of running the recurring timetable generator: which trips
 * were created and which dates were skipped (and why).
 */
public record GenerationResult(Integer timetableId, LocalDate from, LocalDate to, int createdCount, int skippedCount,
		List<CreatedTrip> created, List<SkippedDate> skipped) {

	public record CreatedTrip(Integer tripId, LocalDateTime departureTime, LocalDateTime arrivalTime) {
	}

	public record SkippedDate(LocalDate date, List<String> reasons) {
	}
}

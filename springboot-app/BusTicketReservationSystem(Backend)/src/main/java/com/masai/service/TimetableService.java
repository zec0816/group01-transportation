package com.masai.service;

import java.time.LocalDate;
import java.util.List;

import com.masai.dto.GenerationResult;
import com.masai.dto.TimetableRequest;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Timetable;

/** Module 2 - PROVIDED interface: recurring timetables and the trip generator. */
public interface TimetableService {

	Timetable createTimetable(TimetableRequest request, String key) throws SchedulingException, UserException;

	List<Timetable> viewAllTimetables(String key) throws UserException;

	Timetable viewTimetable(Integer timetableId, String key) throws SchedulingException, UserException;

	/** Stops future generation; trips already generated are kept. */
	Timetable deactivateTimetable(Integer timetableId, String key) throws SchedulingException, UserException;

	Timetable deleteTimetable(Integer timetableId, String key) throws SchedulingException, UserException;

	/**
	 * Creates one Trip per operating day between from and to (both optional; default
	 * to the timetable's validity, starting today). Dates that already have a trip,
	 * are in the past, clash or fail compliance are skipped and reported.
	 */
	GenerationResult generateTrips(Integer timetableId, LocalDate from, LocalDate to, String key)
			throws SchedulingException, UserException;
}

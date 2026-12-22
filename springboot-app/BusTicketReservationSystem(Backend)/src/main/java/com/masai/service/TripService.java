package com.masai.service;

import java.time.LocalDate;
import java.util.List;

import com.masai.dto.SeatMap;
import com.masai.dto.TripAssignmentRequest;
import com.masai.dto.TripAtRisk;
import com.masai.dto.TripCancelRequest;
import com.masai.dto.TripDelayRequest;
import com.masai.dto.TripDisruptionResponse;
import com.masai.dto.TripRequest;
import com.masai.exception.ScheduleConflictException;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Trip;
import com.masai.model.TripStatus;

/**
 * Module 2 - PROVIDED interface: dated trips.
 * Module 3 uses searchTrips / viewTrip / tripSeatMap to sell seats on a trip.
 */
public interface TripService {

	Trip scheduleTrip(TripRequest request, String key)
			throws SchedulingException, ScheduleConflictException, UserException;

	Trip viewTrip(Integer tripId, String key) throws SchedulingException, UserException;

	/** Staff listing with optional filters. */
	List<Trip> viewTrips(LocalDate date, Integer routeId, TripStatus status, String key) throws UserException;

	/** Passenger search: upcoming trips on a date that serve from -> to (origin, stops or destination). */
	List<Trip> searchTrips(String from, String to, LocalDate date, String key)
			throws SchedulingException, UserException;

	/** Change bus and/or driver, with time-clash and compliance checks. */
	Trip reassignTrip(Integer tripId, TripAssignmentRequest request, String key)
			throws SchedulingException, ScheduleConflictException, UserException;

	TripDisruptionResponse delayTrip(Integer tripId, TripDelayRequest request, String key)
			throws SchedulingException, UserException;

	TripDisruptionResponse cancelTrip(Integer tripId, TripCancelRequest request, String key)
			throws SchedulingException, UserException;

	Trip markDeparted(Integer tripId, String key) throws SchedulingException, UserException;

	Trip markCompleted(Integer tripId, String key) throws SchedulingException, UserException;

	SeatMap tripSeatMap(Integer tripId, String key) throws SchedulingException, UserException;

	/** Upcoming trips (next N days) whose bus or driver would now be refused. */
	List<TripAtRisk> tripsAtRisk(Integer days, String key) throws UserException;
}

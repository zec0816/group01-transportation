package com.masai.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
import com.masai.service.TripService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Module 2 - dated trips API: schedule, assign, delay, cancel. */
@RestController
@CrossOrigin("*")
@RequestMapping("/trips")
@Tag(name = "Module 2 - Trips")
public class TripController {

	private final TripService tripService;

	public TripController(TripService tripService) {
		this.tripService = tripService;
	}

	@Operation(summary = "Schedule a one-off trip (409 on time clash or non-compliant bus/driver)")
	@PostMapping
	public ResponseEntity<Trip> scheduleTrip(@Valid @RequestBody TripRequest request, @RequestParam String key)
			throws SchedulingException, ScheduleConflictException, UserException {
		return new ResponseEntity<>(tripService.scheduleTrip(request, key), HttpStatus.CREATED);
	}

	@GetMapping("/{tripId}")
	public ResponseEntity<Trip> viewTrip(@PathVariable Integer tripId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.viewTrip(tripId, key));
	}

	@Operation(summary = "Staff list of trips, optional filters: date, routeId, status")
	@GetMapping
	public ResponseEntity<List<Trip>> viewTrips(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(required = false) Integer routeId, @RequestParam(required = false) TripStatus status,
			@RequestParam String key) throws UserException {
		return ResponseEntity.ok(tripService.viewTrips(date, routeId, status, key));
	}

	@Operation(summary = "Passenger search: upcoming trips on a date from -> to (origin, stop or destination)")
	@GetMapping("/search")
	public ResponseEntity<List<Trip>> searchTrips(@RequestParam String from, @RequestParam String to,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.searchTrips(from, to, date, key));
	}

	@Operation(summary = "Change the bus and/or driver of a trip")
	@PutMapping("/{tripId}/assignment")
	public ResponseEntity<Trip> reassignTrip(@PathVariable Integer tripId, @RequestBody TripAssignmentRequest request,
			@RequestParam String key) throws SchedulingException, ScheduleConflictException, UserException {
		return ResponseEntity.ok(tripService.reassignTrip(tripId, request, key));
	}

	@Operation(summary = "Delay a trip; booked passengers are notified (Module 5 event)")
	@PutMapping("/{tripId}/delay")
	public ResponseEntity<TripDisruptionResponse> delayTrip(@PathVariable Integer tripId,
			@Valid @RequestBody TripDelayRequest request, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.delayTrip(tripId, request, key));
	}

	@Operation(summary = "Cancel a trip; booked passengers are notified (Module 5 event)")
	@PutMapping("/{tripId}/cancel")
	public ResponseEntity<TripDisruptionResponse> cancelTrip(@PathVariable Integer tripId,
			@Valid @RequestBody TripCancelRequest request, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.cancelTrip(tripId, request, key));
	}

	@PutMapping("/{tripId}/depart")
	public ResponseEntity<Trip> markDeparted(@PathVariable Integer tripId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.markDeparted(tripId, key));
	}

	@PutMapping("/{tripId}/complete")
	public ResponseEntity<Trip> markCompleted(@PathVariable Integer tripId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.markCompleted(tripId, key));
	}

	@Operation(summary = "Seat map of the bus running this trip")
	@GetMapping("/{tripId}/seat-map")
	public ResponseEntity<SeatMap> tripSeatMap(@PathVariable Integer tripId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(tripService.tripSeatMap(tripId, key));
	}

	@Operation(summary = "Upcoming trips (next N days, default 7) whose bus or driver is no longer allowed")
	@GetMapping("/at-risk")
	public ResponseEntity<List<TripAtRisk>> tripsAtRisk(@RequestParam(required = false) Integer days,
			@RequestParam String key) throws UserException {
		return ResponseEntity.ok(tripService.tripsAtRisk(days, key));
	}
}

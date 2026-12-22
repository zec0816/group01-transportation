package com.masai.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.masai.dto.GenerationResult;
import com.masai.dto.TimetableRequest;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Timetable;
import com.masai.service.TimetableService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Module 2 - recurring timetable generator API. */
@RestController
@CrossOrigin("*")
@RequestMapping("/timetables")
@Tag(name = "Module 2 - Recurring timetables")
public class TimetableController {

	private final TimetableService timetableService;

	public TimetableController(TimetableService timetableService) {
		this.timetableService = timetableService;
	}

	@PostMapping
	public ResponseEntity<Timetable> createTimetable(@Valid @RequestBody TimetableRequest request,
			@RequestParam String key) throws SchedulingException, UserException {
		return new ResponseEntity<>(timetableService.createTimetable(request, key), HttpStatus.CREATED);
	}

	@GetMapping
	public ResponseEntity<List<Timetable>> viewAllTimetables(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(timetableService.viewAllTimetables(key));
	}

	@GetMapping("/{timetableId}")
	public ResponseEntity<Timetable> viewTimetable(@PathVariable Integer timetableId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(timetableService.viewTimetable(timetableId, key));
	}

	@PutMapping("/{timetableId}/deactivate")
	public ResponseEntity<Timetable> deactivateTimetable(@PathVariable Integer timetableId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(timetableService.deactivateTimetable(timetableId, key));
	}

	@DeleteMapping("/{timetableId}")
	public ResponseEntity<Timetable> deleteTimetable(@PathVariable Integer timetableId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(timetableService.deleteTimetable(timetableId, key));
	}

	@Operation(summary = "Generate dated trips for every operating day in [from, to]; reports skipped dates and why")
	@PostMapping("/{timetableId}/generate")
	public ResponseEntity<GenerationResult> generateTrips(@PathVariable Integer timetableId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam String key) throws SchedulingException, UserException {
		return new ResponseEntity<>(timetableService.generateTrips(timetableId, from, to, key), HttpStatus.CREATED);
	}
}

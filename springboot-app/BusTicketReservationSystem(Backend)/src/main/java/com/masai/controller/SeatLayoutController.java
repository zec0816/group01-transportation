package com.masai.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.masai.dto.SeatMap;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.SeatLayout;
import com.masai.service.SeatLayoutService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Module 2 - seat layout templates API. */
@RestController
@CrossOrigin("*")
@RequestMapping("/seat-layouts")
@Tag(name = "Module 2 - Seat layout templates")
public class SeatLayoutController {

	private final SeatLayoutService seatLayoutService;

	public SeatLayoutController(SeatLayoutService seatLayoutService) {
		this.seatLayoutService = seatLayoutService;
	}

	@Operation(summary = "Create a template, e.g. {name, layoutType: VIP_2_1 | STANDARD_2_2, rowCount, backRowSeats}")
	@PostMapping
	public ResponseEntity<SeatLayout> createLayout(@Valid @RequestBody SeatLayout layout, @RequestParam String key)
			throws SchedulingException, UserException {
		return new ResponseEntity<>(seatLayoutService.createLayout(layout, key), HttpStatus.CREATED);
	}

	@GetMapping
	public ResponseEntity<List<SeatLayout>> viewAllLayouts(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(seatLayoutService.viewAllLayouts(key));
	}

	@GetMapping("/{layoutId}")
	public ResponseEntity<SeatLayout> viewLayout(@PathVariable Integer layoutId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(seatLayoutService.viewLayout(layoutId, key));
	}

	@DeleteMapping("/{layoutId}")
	public ResponseEntity<SeatLayout> deleteLayout(@PathVariable Integer layoutId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(seatLayoutService.deleteLayout(layoutId, key));
	}

	@Operation(summary = "Seat map of a template: rows of seat numbers, null = aisle")
	@GetMapping("/{layoutId}/seat-map")
	public ResponseEntity<SeatMap> seatMap(@PathVariable Integer layoutId, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(seatLayoutService.seatMap(layoutId, key));
	}
}

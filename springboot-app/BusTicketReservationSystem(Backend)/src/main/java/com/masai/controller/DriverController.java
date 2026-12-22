package com.masai.controller;

import java.time.LocalDateTime;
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

import com.masai.exception.DriverException;
import com.masai.exception.UserException;
import com.masai.model.Driver;
import com.masai.model.Trip;
import com.masai.service.DriverService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Module 2 - drivers API (drivers as records, not text). */
@RestController
@CrossOrigin("*")
@RequestMapping("/drivers")
@Tag(name = "Module 2 - Drivers")
public class DriverController {

	private final DriverService driverService;

	public DriverController(DriverService driverService) {
		this.driverService = driverService;
	}

	@PostMapping
	public ResponseEntity<Driver> addDriver(@Valid @RequestBody Driver driver, @RequestParam String key)
			throws DriverException, UserException {
		return new ResponseEntity<>(driverService.addDriver(driver, key), HttpStatus.CREATED);
	}

	@Operation(summary = "Update a driver (only the fields sent are changed)")
	@PutMapping("/{driverId}")
	public ResponseEntity<Driver> updateDriver(@PathVariable Integer driverId, @RequestBody Driver driver,
			@RequestParam String key) throws DriverException, UserException {
		return ResponseEntity.ok(driverService.updateDriver(driverId, driver, key));
	}

	@DeleteMapping("/{driverId}")
	public ResponseEntity<Driver> deleteDriver(@PathVariable Integer driverId, @RequestParam String key)
			throws DriverException, UserException {
		return ResponseEntity.ok(driverService.deleteDriver(driverId, key));
	}

	@GetMapping("/{driverId}")
	public ResponseEntity<Driver> viewDriver(@PathVariable Integer driverId, @RequestParam String key)
			throws DriverException, UserException {
		return ResponseEntity.ok(driverService.viewDriver(driverId, key));
	}

	@GetMapping
	public ResponseEntity<List<Driver>> viewAllDrivers(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(driverService.viewAllDrivers(key));
	}

	@Operation(summary = "Drivers free, active and licensed between two times")
	@GetMapping("/available")
	public ResponseEntity<List<Driver>> availableDrivers(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam String key) throws DriverException, UserException {
		return ResponseEntity.ok(driverService.availableDrivers(from, to, key));
	}

	@Operation(summary = "A driver's duty roster (default: next 7 days)")
	@GetMapping("/{driverId}/schedule")
	public ResponseEntity<List<Trip>> driverSchedule(@PathVariable Integer driverId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam String key) throws DriverException, UserException {
		return ResponseEntity.ok(driverService.driverSchedule(driverId, from, to, key));
	}
}

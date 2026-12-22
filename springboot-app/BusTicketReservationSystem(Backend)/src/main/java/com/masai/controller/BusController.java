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

import com.masai.exception.BusException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.service.BusService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Module 2 - fleet (bus as vehicle) API.
 * Depends on the BusService interface, not on its implementation class.
 */
@RestController
@CrossOrigin("*")
@RequestMapping("Bus")
@Tag(name = "Module 2 - Buses (fleet)")
public class BusController {

	private final BusService busService;

	public BusController(BusService busService) {
		this.busService = busService;
	}

	@Operation(summary = "Add a bus (plateNumber + seatLayoutId or seats)")
	@PostMapping("/add")
	public ResponseEntity<Bus> addBusHandler(@RequestBody Bus bus, @RequestParam String key)
			throws BusException, UserException {
		return new ResponseEntity<Bus>(busService.addBus(bus, key), HttpStatus.CREATED);
	}

	@Operation(summary = "Update a bus (only the fields sent are changed)")
	@PutMapping("/update")
	public ResponseEntity<Bus> updateBusHandler(@RequestBody Bus bus, @RequestParam String key)
			throws BusException, UserException {
		return new ResponseEntity<Bus>(busService.updateBus(bus, key), HttpStatus.ACCEPTED);
	}

	@DeleteMapping("/delete/{busId}")
	public ResponseEntity<Bus> deleteBusHandler(@PathVariable("busId") Integer busId, @RequestParam String key)
			throws BusException, UserException {
		return new ResponseEntity<Bus>(busService.deleteBus(busId, key), HttpStatus.OK);
	}

	@GetMapping("/view/{busId}")
	public ResponseEntity<Bus> viewBusHandler(@PathVariable("busId") Integer busId, @RequestParam String key)
			throws BusException, UserException {
		return new ResponseEntity<Bus>(busService.viewBus(busId, key), HttpStatus.OK);
	}

	@GetMapping("/viewBusByType/{busType}")
	public ResponseEntity<List<Bus>> viewBusByTypeHandler(@PathVariable("busType") String busType,
			@RequestParam String key) throws BusException, UserException {
		return new ResponseEntity<List<Bus>>(busService.viewBusByType(busType, key), HttpStatus.OK);
	}

	@GetMapping("/viewAllBus")
	public ResponseEntity<List<Bus>> viewAllBusHandler(@RequestParam String key) throws BusException, UserException {
		return new ResponseEntity<List<Bus>>(busService.viewAllBus(key), HttpStatus.OK);
	}

	@Operation(summary = "Give a bus a seat layout template (2+1 VIP / 2+2 standard)")
	@PutMapping("/{busId}/seat-layout/{layoutId}")
	public ResponseEntity<Bus> assignSeatLayoutHandler(@PathVariable Integer busId, @PathVariable Integer layoutId,
			@RequestParam String key) throws BusException, UserException {
		return new ResponseEntity<Bus>(busService.assignSeatLayout(busId, layoutId, key), HttpStatus.OK);
	}

	@Operation(summary = "Buses free and compliant between two times, e.g. from=2027-01-05T08:00&to=2027-01-05T13:00")
	@GetMapping("/available")
	public ResponseEntity<List<Bus>> availableBusesHandler(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam String key) throws BusException, UserException {
		return new ResponseEntity<List<Bus>>(busService.availableBuses(from, to, key), HttpStatus.OK);
	}
}

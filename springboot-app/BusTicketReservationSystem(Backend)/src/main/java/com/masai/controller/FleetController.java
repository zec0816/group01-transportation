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

import com.masai.dto.BusDocumentsRequest;
import com.masai.dto.ComplianceReport;
import com.masai.dto.FleetAlert;
import com.masai.dto.MaintenanceCompletion;
import com.masai.dto.MaintenanceRequest;
import com.masai.dto.MaintenanceResponse;
import com.masai.exception.BusException;
import com.masai.exception.DriverException;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.model.MaintenanceRecord;
import com.masai.service.FleetComplianceService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Module 2 - maintenance, road tax, permit and licence tracking API. */
@RestController
@CrossOrigin("*")
@RequestMapping("/fleet")
@Tag(name = "Module 2 - Maintenance & compliance")
public class FleetController {

	private final FleetComplianceService complianceService;

	public FleetController(FleetComplianceService complianceService) {
		this.complianceService = complianceService;
	}

	@Operation(summary = "Update road tax / permit expiry and next service due date of a bus")
	@PutMapping("/buses/{busId}/documents")
	public ResponseEntity<Bus> updateDocuments(@PathVariable Integer busId, @RequestBody BusDocumentsRequest request,
			@RequestParam String key) throws BusException, UserException {
		return ResponseEntity.ok(complianceService.updateDocuments(busId, request, key));
	}

	@Operation(summary = "Can this bus operate on a date (default today)? Lists every blocking issue")
	@GetMapping("/buses/{busId}/compliance")
	public ResponseEntity<ComplianceReport> busCompliance(@PathVariable Integer busId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam String key) throws BusException, UserException {
		return ResponseEntity.ok(complianceService.checkBus(busId, date, key));
	}

	@Operation(summary = "Can this driver drive on a date (default today)?")
	@GetMapping("/drivers/{driverId}/compliance")
	public ResponseEntity<ComplianceReport> driverCompliance(@PathVariable Integer driverId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam String key) throws DriverException, UserException {
		return ResponseEntity.ok(complianceService.checkDriver(driverId, date, key));
	}

	@Operation(summary = "Send a bus for maintenance; returns upcoming trips that now need another bus")
	@PostMapping("/maintenance")
	public ResponseEntity<MaintenanceResponse> startMaintenance(@Valid @RequestBody MaintenanceRequest request,
			@RequestParam String key) throws BusException, SchedulingException, UserException {
		return new ResponseEntity<>(complianceService.startMaintenance(request, key), HttpStatus.CREATED);
	}

	@Operation(summary = "Complete maintenance; a ROUTINE_SERVICE also resets the next service due date")
	@PutMapping("/maintenance/{recordId}/complete")
	public ResponseEntity<MaintenanceRecord> completeMaintenance(@PathVariable Integer recordId,
			@RequestBody(required = false) MaintenanceCompletion completion, @RequestParam String key)
			throws SchedulingException, UserException {
		return ResponseEntity.ok(complianceService.completeMaintenance(recordId, completion, key));
	}

	@GetMapping("/buses/{busId}/maintenance")
	public ResponseEntity<List<MaintenanceRecord>> maintenanceHistory(@PathVariable Integer busId,
			@RequestParam String key) throws BusException, UserException {
		return ResponseEntity.ok(complianceService.maintenanceHistory(busId, key));
	}

	@Operation(summary = "Expired or soon-expiring road tax, permits, services and driver licences")
	@GetMapping("/alerts")
	public ResponseEntity<List<FleetAlert>> alerts(@RequestParam(required = false) Integer withinDays,
			@RequestParam String key) throws UserException {
		return ResponseEntity.ok(complianceService.alerts(withinDays, key));
	}
}

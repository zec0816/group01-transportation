package com.masai.controller;

import java.util.List;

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

import com.masai.dto.ComplaintRequest;
import com.masai.dto.ComplaintUpdateRequest;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.ComplaintStatus;
import com.masai.model.ComplaintTicket;
import com.masai.service.ComplaintService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

/** Module 5 - complaint tickets (UC-28). */
@RestController
@CrossOrigin("*")
@RequestMapping("/complaints")
@Tag(name = "Module 5 - Complaints")
public class ComplaintController {

	private final ComplaintService complaintService;

	public ComplaintController(ComplaintService complaintService) {
		this.complaintService = complaintService;
	}

	@Operation(summary = "Lodge a complaint")
	@PostMapping
	public ResponseEntity<ComplaintTicket> lodge(@Valid @RequestBody ComplaintRequest request,
			@RequestParam String key) throws FeedbackException, UserException {
		return new ResponseEntity<>(complaintService.lodge(request, key), HttpStatus.CREATED);
	}

	@Operation(summary = "The logged-in passenger's complaints")
	@GetMapping("/mine")
	public ResponseEntity<List<ComplaintTicket>> myComplaints(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(complaintService.myComplaints(key));
	}

	@GetMapping("/{ticketId}")
	public ResponseEntity<ComplaintTicket> viewComplaint(@PathVariable Integer ticketId, @RequestParam String key)
			throws FeedbackException, UserException {
		return ResponseEntity.ok(complaintService.viewComplaint(ticketId, key));
	}

	@Operation(summary = "Staff list of complaints, optional filter: status")
	@GetMapping
	public ResponseEntity<List<ComplaintTicket>> viewComplaints(
			@RequestParam(required = false) ComplaintStatus status, @RequestParam String key) throws UserException {
		return ResponseEntity.ok(complaintService.viewComplaints(status, key));
	}

	@Operation(summary = "Move a complaint to its next status; the passenger is notified")
	@PutMapping("/{ticketId}/status")
	public ResponseEntity<ComplaintTicket> updateStatus(@PathVariable Integer ticketId,
			@Valid @RequestBody ComplaintUpdateRequest request, @RequestParam String key)
			throws FeedbackException, UserException {
		return ResponseEntity.ok(complaintService.updateStatus(ticketId, request, key));
	}
}

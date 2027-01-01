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

import com.masai.dto.FeedbackRequest;
import com.masai.dto.FeedbackUpdateRequest;
import com.masai.dto.ReplyRequest;
import com.masai.dto.ReviewableTrip;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Feedback;
import com.masai.service.IFeedbackService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

/** Module 5 (modified) - reviews of trips and operator replies (UC-25, UC-27). */
@RestController
@CrossOrigin("*")
@RequestMapping("/feedback")
@Tag(name = "Module 5 - Feedback")
public class FeedbackController {

	private final IFeedbackService feedbackService;

	public FeedbackController(IFeedbackService feedbackService) {
		this.feedbackService = feedbackService;
	}

	@Operation(summary = "Trips the logged-in passenger boarded and has not reviewed yet")
	@GetMapping("/reviewable-trips")
	public ResponseEntity<List<ReviewableTrip>> reviewableTrips(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(feedbackService.reviewableTrips(key));
	}

	@Operation(summary = "Review a trip (boarded passengers only, once per trip)")
	@PostMapping
	public ResponseEntity<Feedback> addFeedback(@Valid @RequestBody FeedbackRequest request, @RequestParam String key)
			throws FeedbackException, UserException {
		return new ResponseEntity<>(feedbackService.addFeedback(request, key), HttpStatus.CREATED);
	}

	@Operation(summary = "Edit your own review; only the fields sent are changed")
	@PutMapping("/{feedbackId}")
	public ResponseEntity<Feedback> updateFeedback(@PathVariable Integer feedbackId,
			@Valid @RequestBody FeedbackUpdateRequest request, @RequestParam String key)
			throws FeedbackException, UserException {
		return ResponseEntity.ok(feedbackService.updateFeedback(feedbackId, request, key));
	}

	@Operation(summary = "The logged-in passenger's reviews")
	@GetMapping("/mine")
	public ResponseEntity<List<Feedback>> myFeedback(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(feedbackService.myFeedback(key));
	}

	@Operation(summary = "Staff list of reviews, optional filters: tripId, driverId, unanswered")
	@GetMapping
	public ResponseEntity<List<Feedback>> viewAllFeedback(@RequestParam(required = false) Integer tripId,
			@RequestParam(required = false) Integer driverId, @RequestParam(defaultValue = "false") boolean unanswered,
			@RequestParam String key) throws UserException {
		return ResponseEntity.ok(feedbackService.viewAllFeedback(tripId, driverId, unanswered, key));
	}

	@Operation(summary = "Reply to a review; its author is notified")
	@PutMapping("/{feedbackId}/reply")
	public ResponseEntity<Feedback> reply(@PathVariable Integer feedbackId, @Valid @RequestBody ReplyRequest request,
			@RequestParam String key) throws FeedbackException, UserException {
		return ResponseEntity.ok(feedbackService.replyToFeedback(feedbackId, request.reply(), key));
	}
}

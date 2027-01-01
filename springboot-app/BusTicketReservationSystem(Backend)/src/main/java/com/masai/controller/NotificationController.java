package com.masai.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Notification;
import com.masai.service.NotificationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Module 5 - notification centre (UC-29). */
@RestController
@CrossOrigin("*")
@RequestMapping("/notifications")
@Tag(name = "Module 5 - Notifications")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@Operation(summary = "The logged-in passenger's notifications, newest first")
	@GetMapping
	public ResponseEntity<List<Notification>> myNotifications(
			@RequestParam(defaultValue = "false") boolean unreadOnly, @RequestParam String key) throws UserException {
		return ResponseEntity.ok(notificationService.myNotifications(unreadOnly, key));
	}

	@PutMapping("/{notificationId}/read")
	public ResponseEntity<Notification> markRead(@PathVariable Integer notificationId, @RequestParam String key)
			throws FeedbackException, UserException {
		return ResponseEntity.ok(notificationService.markRead(notificationId, key));
	}

	@PutMapping("/read-all")
	public ResponseEntity<Map<String, Integer>> markAllRead(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(Map.of("marked", notificationService.markAllRead(key)));
	}

	@Operation(summary = "Staff: send the trip reminders that are due now, without waiting for the job")
	@PostMapping("/reminders")
	public ResponseEntity<Map<String, Integer>> sendReminders(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(Map.of("sent", notificationService.sendDueReminders(key)));
	}
}

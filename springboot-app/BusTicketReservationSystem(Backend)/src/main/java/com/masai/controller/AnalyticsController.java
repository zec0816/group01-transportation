package com.masai.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.masai.dto.DriverScore;
import com.masai.dto.OperationsDashboard;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.ReportFormat;
import com.masai.service.DashboardService;
import com.masai.service.DriverScoreService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Module 5 - driver performance (UC-26) and the operations dashboard (UC-30). */
@RestController
@CrossOrigin("*")
@RequestMapping("/analytics")
@Tag(name = "Module 5 - Operations analytics")
public class AnalyticsController {

	private final DriverScoreService driverScoreService;
	private final DashboardService dashboardService;

	public AnalyticsController(DriverScoreService driverScoreService, DashboardService dashboardService) {
		this.driverScoreService = driverScoreService;
		this.dashboardService = dashboardService;
	}

	@Operation(summary = "Every driver's performance score, best first")
	@GetMapping("/driver-scores")
	public ResponseEntity<List<DriverScore>> driverScores(@RequestParam String key) throws UserException {
		return ResponseEntity.ok(driverScoreService.rankDrivers(key));
	}

	@GetMapping("/driver-scores/{driverId}")
	public ResponseEntity<DriverScore> driverScore(@PathVariable Integer driverId, @RequestParam String key)
			throws FeedbackException, UserException {
		return ResponseEntity.ok(driverScoreService.getScore(driverId, key));
	}

	@Operation(summary = "Seats filled, revenue, cancellation rate and ratings (default: last 30 days)")
	@GetMapping("/dashboard")
	public ResponseEntity<OperationsDashboard> dashboard(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam String key) throws FeedbackException, UserException {
		return ResponseEntity.ok(dashboardService.getDashboard(from, to, key));
	}

	@Operation(summary = "Download the dashboard as a CSV or PDF file")
	@GetMapping("/report")
	public ResponseEntity<byte[]> report(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam ReportFormat format, @RequestParam String key) throws FeedbackException, UserException {
		byte[] file = dashboardService.exportReport(from, to, format, key);
		String name = "operations-report." + format.name().toLowerCase(Locale.ROOT);
		return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
				.contentType(format == ReportFormat.PDF ? MediaType.APPLICATION_PDF : new MediaType("text", "csv"))
				.body(file);
	}
}

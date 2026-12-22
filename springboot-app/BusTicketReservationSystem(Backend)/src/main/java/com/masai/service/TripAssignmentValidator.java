package com.masai.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.masai.config.SchedulingProperties;
import com.masai.exception.ScheduleConflictException;
import com.masai.model.Bus;
import com.masai.model.Driver;
import com.masai.model.Trip;
import com.masai.repository.TripRepo;

/**
 * Module 2 - bus/driver assignment rules, shared by one-off trips, reassignment
 * and the timetable generator:
 *  1. time-clash prevention: a bus or driver cannot be on two trips whose times
 *     overlap, keeping a turnaround buffer between trips;
 *  2. compliance: the bus must have valid road tax / permit / service and not be
 *     in maintenance, and the driver must be active with a valid licence, on
 *     every day the trip runs.
 */
@Component
public class TripAssignmentValidator {

	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private final TripRepo tripRepo;
	private final FleetComplianceService complianceService;
	private final SchedulingProperties properties;

	public TripAssignmentValidator(TripRepo tripRepo, FleetComplianceService complianceService,
			SchedulingProperties properties) {
		this.tripRepo = tripRepo;
		this.complianceService = complianceService;
		this.properties = properties;
	}

	/** Throws with every reason found, so the operator can fix them all at once. */
	public void check(Bus bus, Driver driver, LocalDateTime start, LocalDateTime end, Integer excludeTripId)
			throws ScheduleConflictException {
		List<String> problems = problems(bus, driver, start, end, excludeTripId);
		if (!problems.isEmpty()) {
			throw new ScheduleConflictException(problems);
		}
	}

	public List<String> problems(Bus bus, Driver driver, LocalDateTime start, LocalDateTime end,
			Integer excludeTripId) {
		List<String> problems = new ArrayList<>(busProblems(bus, start, end, excludeTripId));
		problems.addAll(driverProblems(driver, start, end, excludeTripId));
		return problems;
	}

	public List<String> busProblems(Bus bus, LocalDateTime start, LocalDateTime end, Integer excludeTripId) {
		Set<String> problems = new LinkedHashSet<>();
		for (LocalDate day : daysCovered(start, end)) {
			problems.addAll(complianceService.busIssues(bus, day));
		}
		int buffer = properties.getTurnaroundBufferMinutes();
		for (Trip other : tripRepo.findBusClashes(bus.getBusId(), start.minusMinutes(buffer),
				end.plusMinutes(buffer), exclude(excludeTripId))) {
			problems.add("Time clash: bus " + bus.getPlateNumber() + " is already on " + describe(other)
					+ " (a " + buffer + "-minute turnaround is required between trips)");
		}
		return new ArrayList<>(problems);
	}

	public List<String> driverProblems(Driver driver, LocalDateTime start, LocalDateTime end,
			Integer excludeTripId) {
		Set<String> problems = new LinkedHashSet<>();
		for (LocalDate day : daysCovered(start, end)) {
			problems.addAll(complianceService.driverIssues(driver, day));
		}
		int buffer = properties.getTurnaroundBufferMinutes();
		for (Trip other : tripRepo.findDriverClashes(driver.getDriverId(), start.minusMinutes(buffer),
				end.plusMinutes(buffer), exclude(excludeTripId))) {
			problems.add("Time clash: driver " + driver.getFullName() + " is already on " + describe(other)
					+ " (a " + buffer + "-minute rest is required between trips)");
		}
		return new ArrayList<>(problems);
	}

	/** Every calendar day the trip touches (an overnight trip covers two days). */
	private static List<LocalDate> daysCovered(LocalDateTime start, LocalDateTime end) {
		List<LocalDate> days = new ArrayList<>();
		for (LocalDate d = start.toLocalDate(); !d.isAfter(end.toLocalDate()); d = d.plusDays(1)) {
			days.add(d);
		}
		return days;
	}

	private static Integer exclude(Integer excludeTripId) {
		return excludeTripId == null ? -1 : excludeTripId;
	}

	private static String describe(Trip t) {
		return "trip #" + t.getTripId() + " " + t.getRoute().getRouteFrom() + " -> " + t.getRoute().getRouteTo()
				+ " (" + FMT.format(t.getDepartureTime()) + " to " + FMT.format(t.getArrivalTime()) + ")";
	}
}

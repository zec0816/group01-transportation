package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.bookmybus.api.exception.ScheduleConflictException;
import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.Trip;

/**
 * Bus/driver assignment rules, shared by one-off trips, reassignment and the
 * timetable generator:
 *  1. time-clash prevention: a bus or driver cannot be on two trips that overlap,
 *     keeping a turnaround buffer between trips;
 *  2. compliance: on every day the trip runs (an overnight trip covers two days)
 *     the bus and driver must pass {@link ComplianceRules}.
 */
public class AssignmentValidator {

	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	/** Stands for "no trip to ignore" in the clash queries. */
	private static final long NO_TRIP = -1L;

	private final TripDao tripDao;
	private final ComplianceRules complianceRules;

	public AssignmentValidator(TripDao tripDao, ComplianceRules complianceRules) {
		this.tripDao = tripDao;
		this.complianceRules = complianceRules;
	}

	/** Throws with every problem found, so the operator can fix them all at once. */
	public void check(Connection c, Bus bus, Driver driver, LocalDateTime start, LocalDateTime end,
			Long excludeTripId, int bufferMinutes) throws SQLException, ScheduleConflictException {
		List<String> problems = problems(c, bus, driver, start, end, excludeTripId, bufferMinutes);
		if (!problems.isEmpty()) {
			throw new ScheduleConflictException(problems);
		}
	}

	public List<String> problems(Connection c, Bus bus, Driver driver, LocalDateTime start, LocalDateTime end,
			Long excludeTripId, int bufferMinutes) throws SQLException {
		List<String> problems = new ArrayList<>(busProblems(c, bus, start, end, excludeTripId, bufferMinutes));
		problems.addAll(driverProblems(c, driver, start, end, excludeTripId, bufferMinutes));
		return problems;
	}

	public List<String> busProblems(Connection c, Bus bus, LocalDateTime start, LocalDateTime end,
			Long excludeTripId, int bufferMinutes) throws SQLException {
		Set<String> problems = new LinkedHashSet<>();
		for (LocalDate day : daysCovered(start, end)) {
			problems.addAll(complianceRules.busIssues(c, bus, day));
		}
		for (Trip other : tripDao.busClashes(c, bus.getBusId(), start.minusMinutes(bufferMinutes),
				end.plusMinutes(bufferMinutes), exclude(excludeTripId))) {
			problems.add("Time clash: bus " + bus.getPlateNumber() + " is already on " + describe(other) + " (a "
					+ bufferMinutes + "-minute turnaround is required between trips)");
		}
		return new ArrayList<>(problems);
	}

	public List<String> driverProblems(Connection c, Driver driver, LocalDateTime start, LocalDateTime end,
			Long excludeTripId, int bufferMinutes) throws SQLException {
		Set<String> problems = new LinkedHashSet<>();
		for (LocalDate day : daysCovered(start, end)) {
			problems.addAll(complianceRules.driverIssues(driver, day));
		}
		for (Trip other : tripDao.driverClashes(c, driver.getDriverId(), start.minusMinutes(bufferMinutes),
				end.plusMinutes(bufferMinutes), exclude(excludeTripId))) {
			problems.add("Time clash: driver " + driver.getFullName() + " is already on " + describe(other) + " (a "
					+ bufferMinutes + "-minute rest is required between trips)");
		}
		return new ArrayList<>(problems);
	}

	private static List<LocalDate> daysCovered(LocalDateTime start, LocalDateTime end) {
		List<LocalDate> days = new ArrayList<>();
		for (LocalDate d = start.toLocalDate(); !d.isAfter(end.toLocalDate()); d = d.plusDays(1)) {
			days.add(d);
		}
		return days;
	}

	private static long exclude(Long tripId) {
		return tripId == null ? NO_TRIP : tripId;
	}

	private static String describe(Trip t) {
		return "trip #" + t.getTripId() + " " + t.getRouteName() + " (" + FMT.format(t.getDepartureTime()) + " to "
				+ FMT.format(t.getArrivalTime()) + ")";
	}
}

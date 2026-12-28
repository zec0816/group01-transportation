package com.bookmybus.api.model;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * A recurring departure pattern, e.g. "Kuala Lumpur -> Penang, 08:00, Mon/Wed/Fri,
 * 1 Jan - 31 Mar, bus WXY1234, driver Ali". The generator turns it into dated trips.
 */
public class Timetable implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long timetableId;
	private Long routeId;
	private String routeName;
	private Long busId;
	private String plateNumber;
	private Long driverId;
	private String driverName;
	private LocalTime departureTime;
	private Set<DayOfWeek> operatingDays = EnumSet.noneOf(DayOfWeek.class);
	private LocalDate validFrom;
	private LocalDate validTo;
	private boolean active = true;

	/** True when this timetable has a departure on the given date. */
	public boolean runsOn(LocalDate date) {
		return active && operatingDays.contains(date.getDayOfWeek()) && !date.isBefore(validFrom)
				&& !date.isAfter(validTo);
	}

	public Long getTimetableId() {
		return timetableId;
	}

	public void setTimetableId(Long timetableId) {
		this.timetableId = timetableId;
	}

	public Long getRouteId() {
		return routeId;
	}

	public void setRouteId(Long routeId) {
		this.routeId = routeId;
	}

	public String getRouteName() {
		return routeName;
	}

	public void setRouteName(String routeName) {
		this.routeName = routeName;
	}

	public Long getBusId() {
		return busId;
	}

	public void setBusId(Long busId) {
		this.busId = busId;
	}

	public String getPlateNumber() {
		return plateNumber;
	}

	public void setPlateNumber(String plateNumber) {
		this.plateNumber = plateNumber;
	}

	public Long getDriverId() {
		return driverId;
	}

	public void setDriverId(Long driverId) {
		this.driverId = driverId;
	}

	public String getDriverName() {
		return driverName;
	}

	public void setDriverName(String driverName) {
		this.driverName = driverName;
	}

	public LocalTime getDepartureTime() {
		return departureTime;
	}

	public void setDepartureTime(LocalTime departureTime) {
		this.departureTime = departureTime;
	}

	public Set<DayOfWeek> getOperatingDays() {
		return operatingDays;
	}

	public void setOperatingDays(Set<DayOfWeek> operatingDays) {
		this.operatingDays = operatingDays == null || operatingDays.isEmpty() ? EnumSet.noneOf(DayOfWeek.class)
				: EnumSet.copyOf(operatingDays);
	}

	public LocalDate getValidFrom() {
		return validFrom;
	}

	public void setValidFrom(LocalDate validFrom) {
		this.validFrom = validFrom;
	}

	public LocalDate getValidTo() {
		return validTo;
	}

	public void setValidTo(LocalDate validTo) {
		this.validTo = validTo;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}

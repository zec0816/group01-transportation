package com.bookmybus.api.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A workshop visit of a bus. The bus is blocked from trips from startDate up to
 * and including the completed date (or the expected end date while still open).
 * An open record with no expected end date blocks every later date.
 */
public class MaintenanceRecord implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long recordId;
	private Long busId;
	private String plateNumber;
	private MaintenanceType maintenanceType;
	private String description;
	private LocalDate startDate;
	private LocalDate expectedEndDate;
	/** Null while the bus is still in the workshop. */
	private LocalDate completedDate;
	private BigDecimal cost;

	public boolean isOpen() {
		return completedDate == null;
	}

	/** True when this record keeps the bus off the road on the given date. */
	public boolean blocks(LocalDate date) {
		if (startDate == null || date.isBefore(startDate)) {
			return false;
		}
		LocalDate lastDay = completedDate != null ? completedDate : expectedEndDate;
		return lastDay == null || !date.isAfter(lastDay);
	}

	public Long getRecordId() {
		return recordId;
	}

	public void setRecordId(Long recordId) {
		this.recordId = recordId;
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

	public MaintenanceType getMaintenanceType() {
		return maintenanceType;
	}

	public void setMaintenanceType(MaintenanceType maintenanceType) {
		this.maintenanceType = maintenanceType;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	public LocalDate getExpectedEndDate() {
		return expectedEndDate;
	}

	public void setExpectedEndDate(LocalDate expectedEndDate) {
		this.expectedEndDate = expectedEndDate;
	}

	public LocalDate getCompletedDate() {
		return completedDate;
	}

	public void setCompletedDate(LocalDate completedDate) {
		this.completedDate = completedDate;
	}

	public BigDecimal getCost() {
		return cost;
	}

	public void setCost(BigDecimal cost) {
		this.cost = cost;
	}
}

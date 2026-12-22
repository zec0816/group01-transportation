package com.masai.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Module 2 - a workshop visit of a bus. While a record is open (not completed)
 * the bus is blocked from trips from startDate until expectedEndDate
 * (or indefinitely when no end date is known).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class MaintenanceRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer recordId;

	@JsonIgnore
	@ManyToOne(optional = false)
	private Bus bus;

	@Enumerated(EnumType.STRING)
	private MaintenanceType maintenanceType;

	private String description;

	private LocalDate startDate;

	private LocalDate expectedEndDate;

	/** Null while the bus is still in the workshop. */
	private LocalDate completedDate;

	private BigDecimal cost;

	@JsonProperty("busId")
	public Integer getBusId() {
		return bus == null ? null : bus.getBusId();
	}

	@JsonProperty("open")
	public boolean isOpen() {
		return completedDate == null;
	}

	/** True when this record keeps the bus off the road on the given date. */
	public boolean blocks(LocalDate date) {
		if (startDate == null || date.isBefore(startDate)) {
			return false;
		}
		// the bus is off the road up to and including the last workshop day;
		// an open record with no expected end date blocks every later date
		LocalDate lastDay = completedDate != null ? completedDate : expectedEndDate;
		return lastDay == null || !date.isAfter(lastDay);
	}
}

package com.masai.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Module 2 - a recurring departure pattern, e.g. "KL -> Penang, 08:00, Mon-Fri,
 * 1 Jan - 31 Mar, bus WXY1234, driver Ali". The generator turns it into dated Trips.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Timetable {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer timetableId;

	@ManyToOne(optional = false)
	private Route route;

	@ManyToOne(optional = false)
	private Bus bus;

	@ManyToOne(optional = false)
	private Driver driver;

	private LocalTime departureTime;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "timetable_operating_day", joinColumns = @JoinColumn(name = "timetable_id"))
	@Enumerated(EnumType.STRING)
	private Set<DayOfWeek> operatingDays = EnumSet.noneOf(DayOfWeek.class);

	private LocalDate validFrom;

	private LocalDate validTo;

	private boolean active = true;

	public boolean runsOn(LocalDate date) {
		return active && operatingDays.contains(date.getDayOfWeek())
				&& !date.isBefore(validFrom) && !date.isAfter(validTo);
	}
}

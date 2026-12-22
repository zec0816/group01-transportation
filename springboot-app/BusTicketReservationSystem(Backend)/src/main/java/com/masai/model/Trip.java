package com.masai.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
 * Module 2 - a dated departure of a bus on a route with a driver.
 *
 * In the original app a Bus carried the route and the times directly, so the
 * same bus could not run on different days. Splitting Trip from Bus lets one
 * vehicle make many trips, and lets reservations (Module 3) point at a trip.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Trip {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer tripId;

	@ManyToOne(optional = false)
	private Route route;

	@ManyToOne(optional = false)
	private Bus bus;

	@ManyToOne(optional = false)
	private Driver driver;

	/** Service day of the trip (date of the originally scheduled departure); used for search. */
	private LocalDate serviceDate;

	/** Departure time as originally published. Never changes after creation. */
	private LocalDateTime scheduledDepartureTime;

	/** Current expected departure (scheduled + delay). */
	private LocalDateTime departureTime;

	/** Current expected arrival (scheduled + delay). */
	private LocalDateTime arrivalTime;

	@Enumerated(EnumType.STRING)
	private TripStatus status = TripStatus.SCHEDULED;

	/** Total delay in minutes announced so far. */
	private Integer delayMinutes = 0;

	/** Reason given for the last delay or the cancellation. */
	private String statusReason;

	private Integer totalSeats;

	/** Decremented / incremented by the reservation module (Module 3). */
	private Integer availableSeats;

	/** Recurring timetable this trip was generated from, null for one-off trips. */
	@JsonIgnore
	@ManyToOne
	private Timetable timetable;

	/** Creates a new SCHEDULED trip with every seat of the bus available. */
	public static Trip schedule(Route route, Bus bus, Driver driver, LocalDateTime departure, LocalDateTime arrival,
			Timetable timetable) {
		Trip trip = new Trip();
		trip.setRoute(route);
		trip.setBus(bus);
		trip.setDriver(driver);
		trip.setServiceDate(departure.toLocalDate());
		trip.setScheduledDepartureTime(departure);
		trip.setDepartureTime(departure);
		trip.setArrivalTime(arrival);
		trip.setStatus(TripStatus.SCHEDULED);
		trip.setDelayMinutes(0);
		trip.setTotalSeats(bus.getSeats());
		trip.setAvailableSeats(bus.getSeats());
		trip.setTimetable(timetable);
		return trip;
	}

	@JsonProperty("timetableId")
	public Integer getTimetableId() {
		return timetable == null ? null : timetable.getTimetableId();
	}

	@JsonIgnore
	public int getBookedSeats() {
		if (totalSeats == null || availableSeats == null) {
			return 0;
		}
		return totalSeats - availableSeats;
	}

	@Override
	public String toString() {
		return "Trip [tripId=" + tripId + ", departureTime=" + departureTime + ", status=" + status + "]";
	}
}

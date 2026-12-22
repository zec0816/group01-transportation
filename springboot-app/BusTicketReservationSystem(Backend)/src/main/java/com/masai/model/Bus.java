package com.masai.model;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;

/**
 * Module 2 (modified) - a bus is now a VEHICLE: plate number, type, seat layout,
 * road tax / permit / service dates. The dated departures it makes are {@link Trip}s.
 *
 * The fields under "legacy" are the original route/time fields of the base app.
 * They are kept only so the existing Reservation and Feedback code (Modules 3 and 5)
 * keeps compiling until those modules move their bookings to Trip.
 */
@Entity
@Getter
@Setter
public class Bus {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Integer busId;

	private String busName;

	/** Malaysian registration plate, stored upper case without spaces, e.g. WXY1234. */
	@Column(unique = true)
	private String plateNumber;

	private String busType;

	/** Total seats. Taken from the seat layout when one is assigned. */
	private Integer seats;

	@ManyToOne
	private SeatLayout seatLayout;

	/** Write-only convenience for requests: {"seatLayoutId": 1} instead of a nested object. */
	@Transient
	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private Integer seatLayoutId;

	@Enumerated(EnumType.STRING)
	private BusStatus status = BusStatus.ACTIVE;

	/** Road tax (LKM) expiry date. */
	private LocalDate roadTaxExpiry;

	/** Operating permit (APAD) expiry date. */
	private LocalDate permitExpiry;

	private LocalDate lastServiceDate;

	private LocalDate nextServiceDue;

	// ---------------- legacy fields (base app) ----------------

	private String driverName;

	private String routeFrom;

	private String routeTo;

	private LocalTime arrivalTime;

	private LocalTime departureTime;

	private Integer availableSeats;

	@ManyToOne
	@JsonIgnore
	private Route route;

	public BusStatus getStatus() {
		return status == null ? BusStatus.ACTIVE : status;
	}

	@Override
	public String toString() {
		return "Bus [busId=" + busId + ", busName=" + busName + ", plateNumber=" + plateNumber + ", busType="
				+ busType + ", seats=" + seats + ", status=" + getStatus() + "]";
	}
}

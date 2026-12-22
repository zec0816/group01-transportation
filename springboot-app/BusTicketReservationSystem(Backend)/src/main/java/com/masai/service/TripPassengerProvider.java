package com.masai.service;

import java.util.List;

import com.masai.dto.AffectedPassenger;
import com.masai.model.Trip;

/**
 * Module 2 - REQUIRED interface: "who is booked on this trip?".
 *
 * Bookings belong to Module 3 (Seat Booking & Reservation). Module 2 needs the
 * list only to tell Module 5 whom to notify when a trip is delayed or cancelled.
 * Until Module 3 links reservations to trips, {@link LegacyReservationPassengerProvider}
 * answers from the base app's reservations (same bus, same date). Module 3 can
 * replace it by registering its own implementation marked @Primary.
 */
public interface TripPassengerProvider {

	List<AffectedPassenger> passengersOf(Trip trip);
}

package com.bookmybus.api.service;

import java.util.List;

import com.bookmybus.api.dto.AffectedPassenger;
import com.bookmybus.api.model.Trip;

/**
 * "Who is booked on this trip?" Provided by the booking module (Module 3, bundle
 * bookmybus-booking). Module 2 uses it only to know whom to notify when a trip is
 * delayed or cancelled; it binds as an optional, dynamic reference.
 */
public interface TripPassengerProvider {

	List<AffectedPassenger> passengersOf(Trip trip);
}

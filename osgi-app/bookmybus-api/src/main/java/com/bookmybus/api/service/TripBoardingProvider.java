package com.bookmybus.api.service;

/**
 * "Did this passenger board this trip?" Defined by Module 5, to be provided by the booking module
 * (Module 3), which records boarding at QR check-in. Module 5 uses it so that only passengers who
 * travelled can review a trip; it binds as an optional, dynamic reference.
 */
public interface TripBoardingProvider {

	boolean hasBoarded(Long userId, Long tripId);
}

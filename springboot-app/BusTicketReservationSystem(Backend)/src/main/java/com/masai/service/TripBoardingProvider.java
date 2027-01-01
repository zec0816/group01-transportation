package com.masai.service;

import com.masai.model.Trip;

/**
 * Module 5 - REQUIRED interface: "did this passenger board this trip?".
 *
 * Boarding is recorded at QR check-in, which belongs to Module 3. Until then
 * {@link BookedPassengerBoardingProvider} treats every booked passenger as boarded. Module 3 can
 * replace it by registering its own implementation marked @Primary.
 */
public interface TripBoardingProvider {

	boolean hasBoarded(Integer userId, Trip trip);
}

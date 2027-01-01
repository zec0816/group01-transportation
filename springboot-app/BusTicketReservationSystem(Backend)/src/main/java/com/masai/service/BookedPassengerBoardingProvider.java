package com.masai.service;

import org.springframework.stereotype.Component;

import com.masai.model.Trip;

/** Module 5 - default {@link TripBoardingProvider}: a passenger booked on the trip counts as boarded. */
@Component
public class BookedPassengerBoardingProvider implements TripBoardingProvider {

	private final TripPassengerProvider passengerProvider;

	public BookedPassengerBoardingProvider(TripPassengerProvider passengerProvider) {
		this.passengerProvider = passengerProvider;
	}

	@Override
	public boolean hasBoarded(Integer userId, Trip trip) {
		return passengerProvider.passengersOf(trip).stream().anyMatch(p -> p.userId().equals(userId));
	}
}

package com.masai.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.masai.dto.AffectedPassenger;
import com.masai.model.Trip;
import com.masai.model.User;

import jakarta.persistence.EntityManager;

/**
 * Module 2 - default {@link TripPassengerProvider} over the base app's data model:
 * a user's reservation points at a Bus and a date, so the passengers of a trip are
 * the users whose reservation is for the trip's bus on the trip's service date.
 */
@Component
public class LegacyReservationPassengerProvider implements TripPassengerProvider {

	private final EntityManager entityManager;

	public LegacyReservationPassengerProvider(EntityManager entityManager) {
		this.entityManager = entityManager;
	}

	@Override
	public List<AffectedPassenger> passengersOf(Trip trip) {
		List<User> users = entityManager.createQuery(
				"select u from User u join u.reservation r where r.bus.busId = :busId and r.reservationDate = :date",
				User.class)
				.setParameter("busId", trip.getBus().getBusId())
				.setParameter("date", trip.getServiceDate())
				.getResultList();
		return users.stream()
				.map(u -> new AffectedPassenger(u.getUserLoginId(), fullName(u), u.getEmail(), u.getContact(),
						u.getReservation().getReservationId()))
				.toList();
	}

	private static String fullName(User u) {
		String first = u.getFirstName() == null ? "" : u.getFirstName();
		String last = u.getLastName() == null ? "" : u.getLastName();
		String name = (first + " " + last).trim();
		return name.isEmpty() ? u.getUserName() : name;
	}
}

package com.masai.service;

import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.masai.exception.UserException;
import com.masai.model.CurrentUserSession;
import com.masai.model.User;
import com.masai.repository.UserRepo;

/**
 * Module 5 - finds the logged-in passenger behind a session key. Staff are refused: in the base app
 * the admin session uses user id 1, which can also belong to a passenger.
 */
@Component
public class PassengerGuard {

	private static final Set<String> STAFF_TYPES = Set.of("admin", "operator");

	private final AccessGuard accessGuard;
	private final UserRepo userRepo;

	public PassengerGuard(AccessGuard accessGuard, UserRepo userRepo) {
		this.accessGuard = accessGuard;
		this.userRepo = userRepo;
	}

	public static boolean isStaff(CurrentUserSession session) {
		return session.getType() != null && STAFF_TYPES.contains(session.getType().toLowerCase(Locale.ROOT));
	}

	public User requirePassenger(String key, String action) throws UserException {
		CurrentUserSession session = accessGuard.requireLogin(key, action);
		if (isStaff(session)) {
			throw new UserException("Only passengers can " + action);
		}
		return userRepo.findById(session.getUserId())
				.orElseThrow(() -> new UserException("User with Id " + session.getUserId() + " not found"));
	}

	public static String fullName(User user) {
		String first = user.getFirstName() == null ? "" : user.getFirstName();
		String last = user.getLastName() == null ? "" : user.getLastName();
		String name = (first + " " + last).trim();
		return name.isEmpty() ? user.getUserName() : name;
	}
}

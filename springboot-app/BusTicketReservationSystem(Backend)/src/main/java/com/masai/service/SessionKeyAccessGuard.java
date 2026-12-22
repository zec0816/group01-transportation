package com.masai.service;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.masai.exception.UserException;
import com.masai.model.CurrentUserSession;
import com.masai.repository.SessionRepo;

/**
 * Module 2 - default {@link AccessGuard} built on the base app's session key
 * (CurrentUserSession.uuid). Session type "admin" (and "operator", which Module 1
 * adds) count as staff.
 */
@Component
public class SessionKeyAccessGuard implements AccessGuard {

	private static final Set<String> STAFF_TYPES = Set.of("admin", "operator");

	private final SessionRepo sessionRepo;

	public SessionKeyAccessGuard(SessionRepo sessionRepo) {
		this.sessionRepo = sessionRepo;
	}

	@Override
	public CurrentUserSession requireLogin(String key, String action) throws UserException {
		CurrentUserSession session = key == null ? null : sessionRepo.findByUuid(key);
		if (session == null) {
			throw new UserException("Please provide a valid key to " + action);
		}
		return session;
	}

	@Override
	public CurrentUserSession requireStaff(String key, String action) throws UserException {
		CurrentUserSession session = requireLogin(key, action);
		if (session.getType() == null || !STAFF_TYPES.contains(session.getType().toLowerCase())) {
			throw new UserException("Unauthorized Access! Only Admin or Operator can " + action);
		}
		return session;
	}
}

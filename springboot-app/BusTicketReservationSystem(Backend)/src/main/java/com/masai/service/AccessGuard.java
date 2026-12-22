package com.masai.service;

import com.masai.exception.UserException;
import com.masai.model.CurrentUserSession;

/**
 * Module 2 - REQUIRED interface: "who is calling and what may they do?".
 *
 * Module 2 services only depend on this interface, never on how login works.
 * The current implementation reads the session key of the base app
 * ({@link SessionKeyAccessGuard}); when Module 1 introduces JWT and database
 * roles it can supply its own implementation (marked @Primary) and no Module 2
 * code has to change.
 */
public interface AccessGuard {

	/** Any logged-in user (passenger, operator or admin). */
	CurrentUserSession requireLogin(String key, String action) throws UserException;

	/** Staff only: ADMIN or OPERATOR. Used for every fleet / schedule change. */
	CurrentUserSession requireStaff(String key, String action) throws UserException;
}

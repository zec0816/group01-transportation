package com.bookmybus.api.exception;

import java.util.List;

/**
 * The bus or driver cannot take the trip: a time clash, expired documents,
 * maintenance or an inactive driver. Carries every reason so they can be fixed at once.
 */
public class ScheduleConflictException extends FleetException {

	private static final long serialVersionUID = 1L;

	private final List<String> reasons;

	public ScheduleConflictException(List<String> reasons) {
		super(String.join("; ", reasons));
		this.reasons = List.copyOf(reasons);
	}

	public List<String> getReasons() {
		return reasons;
	}
}

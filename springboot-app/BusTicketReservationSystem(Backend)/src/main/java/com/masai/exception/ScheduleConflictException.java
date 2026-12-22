package com.masai.exception;

import java.util.List;

/**
 * Module 2 - a trip cannot be scheduled because the bus or driver is already
 * busy at that time (time clash) or is not allowed to operate (expired road tax,
 * permit, licence, service overdue, in maintenance). Returned as HTTP 409.
 */
public class ScheduleConflictException extends Exception {

	private final List<String> reasons;

	public ScheduleConflictException(List<String> reasons) {
		super(String.join("; ", reasons));
		this.reasons = List.copyOf(reasons);
	}

	public List<String> getReasons() {
		return reasons;
	}
}

package com.masai.exception;

/** Module 2 - invalid request or missing record in route/fleet/trip scheduling. */
public class SchedulingException extends Exception {

	public SchedulingException(String message) {
		super(message);
	}
}

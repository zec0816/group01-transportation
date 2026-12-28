package com.bookmybus.api.exception;

/** A Module 2 request was rejected: unknown id, invalid input or a business rule. */
public class FleetException extends Exception {

	private static final long serialVersionUID = 1L;

	public FleetException(String message) {
		super(message);
	}

	public FleetException(String message, Throwable cause) {
		super(message, cause);
	}
}

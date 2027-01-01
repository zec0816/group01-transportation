package com.bookmybus.api.exception;

/** A Module 5 request was rejected: unknown id, invalid input or a business rule. */
public class FeedbackException extends Exception {

	private static final long serialVersionUID = 1L;

	public FeedbackException(String message) {
		super(message);
	}

	public FeedbackException(String message, Throwable cause) {
		super(message, cause);
	}
}

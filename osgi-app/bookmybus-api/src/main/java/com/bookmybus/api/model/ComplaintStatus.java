package com.bookmybus.api.model;

/**
 * Module 5 - life cycle of a complaint:
 * OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED, and RESOLVED -> IN_PROGRESS to reopen it.
 */
public enum ComplaintStatus {
	OPEN, IN_PROGRESS, RESOLVED, CLOSED;

	public boolean canMoveTo(ComplaintStatus next) {
		return switch (this) {
		case OPEN -> next == IN_PROGRESS;
		case IN_PROGRESS -> next == RESOLVED;
		case RESOLVED -> next == CLOSED || next == IN_PROGRESS;
		case CLOSED -> false;
		};
	}
}

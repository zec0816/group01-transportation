package com.masai.model;

/**
 * Module 2 - seat layout templates.
 * VIP_2_1: two seats left of the aisle, one seat right (wider seats, fewer per bus).
 * STANDARD_2_2: two seats on each side of the aisle.
 */
public enum SeatLayoutType {

	VIP_2_1("VIP 2+1", 2, 1),
	STANDARD_2_2("Standard 2+2", 2, 2);

	private final String label;
	private final int leftSeats;
	private final int rightSeats;

	SeatLayoutType(String label, int leftSeats, int rightSeats) {
		this.label = label;
		this.leftSeats = leftSeats;
		this.rightSeats = rightSeats;
	}

	public String getLabel() {
		return label;
	}

	public int getLeftSeats() {
		return leftSeats;
	}

	public int getRightSeats() {
		return rightSeats;
	}

	public int getSeatsPerRow() {
		return leftSeats + rightSeats;
	}
}

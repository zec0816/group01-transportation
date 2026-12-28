package com.bookmybus.api.model;

/** Seat layout templates: seats left of the aisle + seats right of the aisle. */
public enum LayoutType {
	VIP_2_1(2, 1, "2+1 VIP"),
	STANDARD_2_2(2, 2, "2+2 Standard");

	private final int leftSeats;
	private final int rightSeats;
	private final String label;

	LayoutType(int leftSeats, int rightSeats, String label) {
		this.leftSeats = leftSeats;
		this.rightSeats = rightSeats;
		this.label = label;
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

	public String getLabel() {
		return label;
	}
}

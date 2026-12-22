package com.masai.dto;

import java.util.List;

/**
 * Module 2 - seat map generated from a seat layout template.
 * Each row lists seat numbers from left to right; null marks the aisle.
 * Module 3 overlays booked/held seats on top of this.
 */
public record SeatMap(Integer layoutId, String layoutName, String layoutType, int totalSeats,
		List<List<String>> rows, List<String> seatNumbers) {
}

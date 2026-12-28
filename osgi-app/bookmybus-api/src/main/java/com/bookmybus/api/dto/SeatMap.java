package com.bookmybus.api.dto;

import java.io.Serializable;
import java.util.List;

/**
 * Seat numbers of a layout, row by row. In each row a null entry is the aisle,
 * e.g. [3A, 3B, null, 3C] for a 2+1 layout.
 */
public record SeatMap(Long layoutId, String layoutName, String layoutType, int totalSeats, List<List<String>> rows,
		List<String> seatNumbers) implements Serializable {
}

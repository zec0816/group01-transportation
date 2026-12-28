package com.bookmybus.fleet.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.bookmybus.api.dto.SeatMap;
import com.bookmybus.api.model.LayoutType;
import com.bookmybus.api.model.SeatLayout;

/**
 * Seat numbers are row number + letter. For a 2+1 layout row 3 is [3A, 3B, aisle, 3C];
 * for 2+2 it is [3A, 3B, aisle, 3C, 3D]. The optional back row has no aisle.
 */
public final class SeatMapBuilder {

	private static final String LETTERS = "ABCDEFGH";

	private SeatMapBuilder() {
	}

	public static SeatMap build(SeatLayout layout) {
		LayoutType type = layout.getLayoutType();
		List<List<String>> rows = new ArrayList<>();
		List<String> seatNumbers = new ArrayList<>();
		for (int row = 1; row <= layout.getRowCount(); row++) {
			List<String> seats = new ArrayList<>();
			int letter = 0;
			for (int i = 0; i < type.getLeftSeats(); i++) {
				seats.add(row + String.valueOf(LETTERS.charAt(letter++)));
			}
			seats.add(null); // aisle
			for (int i = 0; i < type.getRightSeats(); i++) {
				seats.add(row + String.valueOf(LETTERS.charAt(letter++)));
			}
			rows.add(seats);
			seats.stream().filter(Objects::nonNull).forEach(seatNumbers::add);
		}
		if (layout.getBackRowSeats() > 0) {
			int row = layout.getRowCount() + 1;
			List<String> seats = new ArrayList<>();
			for (int i = 0; i < layout.getBackRowSeats(); i++) {
				seats.add(row + String.valueOf(LETTERS.charAt(i)));
			}
			rows.add(seats);
			seatNumbers.addAll(seats);
		}
		return new SeatMap(layout.getLayoutId(), layout.getName(), type.getLabel(), layout.getTotalSeats(), rows,
				seatNumbers);
	}
}

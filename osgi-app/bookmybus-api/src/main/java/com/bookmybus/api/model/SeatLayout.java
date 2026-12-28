package com.bookmybus.api.model;

import java.io.Serializable;

/**
 * A seat layout template, e.g. "VIP 2+1": rows of 2 + 1 seats with an aisle,
 * plus an optional back row without an aisle.
 */
public class SeatLayout implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long layoutId;
	private String name;
	private LayoutType layoutType;
	private int rowCount;
	private int backRowSeats;

	public SeatLayout() {
	}

	public SeatLayout(Long layoutId, String name, LayoutType layoutType, int rowCount, int backRowSeats) {
		this.layoutId = layoutId;
		this.name = name;
		this.layoutType = layoutType;
		this.rowCount = rowCount;
		this.backRowSeats = backRowSeats;
	}

	public int getTotalSeats() {
		return rowCount * layoutType.getSeatsPerRow() + backRowSeats;
	}

	public Long getLayoutId() {
		return layoutId;
	}

	public void setLayoutId(Long layoutId) {
		this.layoutId = layoutId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public LayoutType getLayoutType() {
		return layoutType;
	}

	public void setLayoutType(LayoutType layoutType) {
		this.layoutType = layoutType;
	}

	public int getRowCount() {
		return rowCount;
	}

	public void setRowCount(int rowCount) {
		this.rowCount = rowCount;
	}

	public int getBackRowSeats() {
		return backRowSeats;
	}

	public void setBackRowSeats(int backRowSeats) {
		this.backRowSeats = backRowSeats;
	}
}

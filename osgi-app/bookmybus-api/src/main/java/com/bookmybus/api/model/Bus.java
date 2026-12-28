package com.bookmybus.api.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * A vehicle in the fleet. Routes and times are not stored on the bus: each dated
 * departure is a {@link Trip}. The seat count comes from the bus's seat layout.
 */
public class Bus implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long busId;
	/** Malaysian plate without spaces, e.g. WXY1234. Unique. */
	private String plateNumber;
	private String busName;
	private BusType busType;
	private Long seatLayoutId;
	private String seatLayoutName;
	private int seats;
	private BusStatus status = BusStatus.ACTIVE;
	private LocalDate roadTaxExpiry;
	private LocalDate permitExpiry;
	private LocalDate lastServiceDate;
	private LocalDate nextServiceDue;

	public Long getBusId() {
		return busId;
	}

	public void setBusId(Long busId) {
		this.busId = busId;
	}

	public String getPlateNumber() {
		return plateNumber;
	}

	public void setPlateNumber(String plateNumber) {
		this.plateNumber = plateNumber;
	}

	public String getBusName() {
		return busName;
	}

	public void setBusName(String busName) {
		this.busName = busName;
	}

	public BusType getBusType() {
		return busType;
	}

	public void setBusType(BusType busType) {
		this.busType = busType;
	}

	public Long getSeatLayoutId() {
		return seatLayoutId;
	}

	public void setSeatLayoutId(Long seatLayoutId) {
		this.seatLayoutId = seatLayoutId;
	}

	public String getSeatLayoutName() {
		return seatLayoutName;
	}

	public void setSeatLayoutName(String seatLayoutName) {
		this.seatLayoutName = seatLayoutName;
	}

	public int getSeats() {
		return seats;
	}

	public void setSeats(int seats) {
		this.seats = seats;
	}

	public BusStatus getStatus() {
		return status;
	}

	public void setStatus(BusStatus status) {
		this.status = status;
	}

	public LocalDate getRoadTaxExpiry() {
		return roadTaxExpiry;
	}

	public void setRoadTaxExpiry(LocalDate roadTaxExpiry) {
		this.roadTaxExpiry = roadTaxExpiry;
	}

	public LocalDate getPermitExpiry() {
		return permitExpiry;
	}

	public void setPermitExpiry(LocalDate permitExpiry) {
		this.permitExpiry = permitExpiry;
	}

	public LocalDate getLastServiceDate() {
		return lastServiceDate;
	}

	public void setLastServiceDate(LocalDate lastServiceDate) {
		this.lastServiceDate = lastServiceDate;
	}

	public LocalDate getNextServiceDue() {
		return nextServiceDue;
	}

	public void setNextServiceDue(LocalDate nextServiceDue) {
		this.nextServiceDue = nextServiceDue;
	}

	@Override
	public String toString() {
		return "Bus #" + busId + " " + plateNumber;
	}
}

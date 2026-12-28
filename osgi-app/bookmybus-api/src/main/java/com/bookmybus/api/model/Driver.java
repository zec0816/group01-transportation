package com.bookmybus.api.model;

import java.io.Serializable;
import java.time.LocalDate;

/** A bus driver. Only ACTIVE drivers with a valid licence can be given trips. */
public class Driver implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long driverId;
	private String fullName;
	/** Licence number without spaces, upper case. Unique. */
	private String licenceNumber;
	private LocalDate licenceExpiry;
	/** Malaysian mobile number, e.g. 0123456789. */
	private String phone;
	private DriverStatus status = DriverStatus.ACTIVE;

	public Long getDriverId() {
		return driverId;
	}

	public void setDriverId(Long driverId) {
		this.driverId = driverId;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getLicenceNumber() {
		return licenceNumber;
	}

	public void setLicenceNumber(String licenceNumber) {
		this.licenceNumber = licenceNumber;
	}

	public LocalDate getLicenceExpiry() {
		return licenceExpiry;
	}

	public void setLicenceExpiry(LocalDate licenceExpiry) {
		this.licenceExpiry = licenceExpiry;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public DriverStatus getStatus() {
		return status;
	}

	public void setStatus(DriverStatus status) {
		this.status = status;
	}

	@Override
	public String toString() {
		return "Driver #" + driverId + " " + fullName;
	}
}

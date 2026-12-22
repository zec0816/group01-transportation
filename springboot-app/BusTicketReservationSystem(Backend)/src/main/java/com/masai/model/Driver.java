package com.masai.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Module 2 - a bus driver as a proper record.
 * Replaces the free-text Bus.driverName of the original app so that a driver
 * can be checked for licence validity and double-booking.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Driver {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer driverId;

	@NotBlank(message = "Driver name is mandatory")
	private String fullName;

	/** Malaysian driving licence number (GDL/PSV); unique per driver. */
	@NotBlank(message = "Licence number is mandatory")
	@Column(unique = true)
	private String licenceNumber;

	@NotNull(message = "Licence expiry date is mandatory")
	private LocalDate licenceExpiry;

	/** Malaysian mobile number, e.g. 0123456789 or 01123456789. */
	@Pattern(regexp = "^01\\d{8,9}$", message = "Phone must be a Malaysian mobile number, e.g. 0123456789")
	private String phone;

	@Enumerated(EnumType.STRING)
	private DriverStatus status = DriverStatus.ACTIVE;

	public DriverStatus getStatus() {
		return status == null ? DriverStatus.ACTIVE : status;
	}

	@Override
	public String toString() {
		return "Driver [driverId=" + driverId + ", fullName=" + fullName + ", licenceNumber=" + licenceNumber + "]";
	}
}

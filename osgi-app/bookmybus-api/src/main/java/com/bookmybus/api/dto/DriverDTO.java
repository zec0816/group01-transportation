package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;

import com.bookmybus.api.model.DriverStatus;

/** Create a driver (driverId null) or update one; null fields are left unchanged on update. */
public record DriverDTO(Long driverId, String fullName, String licenceNumber, LocalDate licenceExpiry, String phone,
		DriverStatus status) implements Serializable {
}

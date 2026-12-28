package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;

import com.bookmybus.api.model.BusStatus;
import com.bookmybus.api.model.BusType;

/**
 * Create a bus (busId null; plateNumber and seatLayoutId required) or update one;
 * null fields are left unchanged on update.
 */
public record BusDTO(Long busId, String plateNumber, String busName, BusType busType, Long seatLayoutId,
		BusStatus status, LocalDate roadTaxExpiry, LocalDate permitExpiry, LocalDate nextServiceDue)
		implements Serializable {
}

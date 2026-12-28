package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;

import com.bookmybus.api.model.MaintenanceType;

/** Send a bus to the workshop. A null expectedEndDate blocks the bus until it is completed. */
public record MaintenanceDTO(Long busId, MaintenanceType maintenanceType, String description, LocalDate startDate,
		LocalDate expectedEndDate) implements Serializable {
}

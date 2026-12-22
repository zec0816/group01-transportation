package com.masai.dto;

import java.time.LocalDate;

import com.masai.model.MaintenanceType;

import jakarta.validation.constraints.NotNull;

/** Module 2 - send a bus to the workshop. expectedEndDate may be null if unknown (blocks until completed). */
public record MaintenanceRequest(
		@NotNull(message = "busId is mandatory") Integer busId,
		@NotNull(message = "maintenanceType is mandatory (ROUTINE_SERVICE, REPAIR, INSPECTION)") MaintenanceType maintenanceType,
		String description,
		@NotNull(message = "startDate is mandatory") LocalDate startDate,
		LocalDate expectedEndDate) {
}

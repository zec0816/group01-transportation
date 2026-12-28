package com.bookmybus.api.dto;

import java.io.Serializable;
import java.util.List;

import com.bookmybus.api.model.MaintenanceRecord;

/** The saved workshop record and the upcoming trips that now need another bus. */
public record MaintenanceResult(MaintenanceRecord record, List<TripAtRisk> tripsNeedingReassignment)
		implements Serializable {
}

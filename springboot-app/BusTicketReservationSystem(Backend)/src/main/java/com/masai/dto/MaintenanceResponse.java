package com.masai.dto;

import java.util.List;

import com.masai.model.MaintenanceRecord;

/** Module 2 - a maintenance record plus the upcoming trips it now blocks (they need a replacement bus). */
public record MaintenanceResponse(MaintenanceRecord record, List<TripAtRisk> tripsNeedingReassignment) {
}

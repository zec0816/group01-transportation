package com.masai.model;

/**
 * Module 2 - lifecycle status of a bus (vehicle).
 * Maintenance is not a status: it is derived from open {@link MaintenanceRecord}s
 * so that a bus can be blocked only for the days it is actually in the workshop.
 */
public enum BusStatus {
	ACTIVE,
	RETIRED
}

package com.bookmybus.api.model;

/** Completing a ROUTINE_SERVICE also resets the bus's next service due date. */
public enum MaintenanceType {
	ROUTINE_SERVICE, REPAIR, INSPECTION
}

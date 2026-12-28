package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * A document or service date that has expired or falls due soon.
 * subject is BUS or DRIVER; item is ROAD_TAX, PERMIT, SERVICE or LICENCE;
 * severity is EXPIRED or DUE_SOON.
 */
public record FleetAlert(String subject, Long id, String name, String item, LocalDate dueDate, long daysLeft,
		String severity) implements Serializable {
}

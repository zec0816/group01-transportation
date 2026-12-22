package com.masai.dto;

import java.time.LocalDate;

/**
 * Module 2 - an expired or soon-expiring item: road tax, permit, service or driver licence.
 * severity is EXPIRED (already past) or DUE_SOON (within the alert window).
 */
public record FleetAlert(String subject, Integer id, String name, String item, LocalDate dueDate, long daysLeft,
		String severity) {
}

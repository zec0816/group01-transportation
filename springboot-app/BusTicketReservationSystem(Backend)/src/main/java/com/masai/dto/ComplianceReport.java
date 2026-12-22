package com.masai.dto;

import java.time.LocalDate;
import java.util.List;

/** Module 2 - whether a bus or driver may operate on a date, and if not, why. */
public record ComplianceReport(String subject, Integer id, String name, LocalDate date, boolean operable,
		List<String> issues) {
}

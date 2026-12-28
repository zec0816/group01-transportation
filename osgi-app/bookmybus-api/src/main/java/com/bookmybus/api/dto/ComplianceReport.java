package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/** Whether a bus or driver may be given trips on a date; issues lists every reason it may not. */
public record ComplianceReport(String subject, Long id, String name, LocalDate date, boolean compliant,
		List<String> issues) implements Serializable {
}

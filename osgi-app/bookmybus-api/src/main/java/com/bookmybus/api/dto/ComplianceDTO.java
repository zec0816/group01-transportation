package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;

/** New document dates for a bus; null fields are left unchanged. */
public record ComplianceDTO(LocalDate roadTaxExpiry, LocalDate permitExpiry, LocalDate nextServiceDue)
		implements Serializable {
}

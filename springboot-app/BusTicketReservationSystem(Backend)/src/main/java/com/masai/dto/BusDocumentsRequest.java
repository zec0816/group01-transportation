package com.masai.dto;

import java.time.LocalDate;

/** Module 2 - update road tax, permit and service due dates of a bus. Null keeps the current value. */
public record BusDocumentsRequest(LocalDate roadTaxExpiry, LocalDate permitExpiry, LocalDate nextServiceDue) {
}

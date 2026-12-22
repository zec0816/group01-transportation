package com.masai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Module 2 - close a maintenance record. completedDate defaults to today; for a
 * ROUTINE_SERVICE nextServiceDue defaults to completedDate + service interval.
 */
public record MaintenanceCompletion(LocalDate completedDate, BigDecimal cost, LocalDate nextServiceDue) {
}

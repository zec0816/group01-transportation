package com.bookmybus.api.service;

import java.time.LocalDate;

import com.bookmybus.api.dto.PaymentSummary;

/**
 * "How much was collected and refunded?" Defined by Module 5, to be provided by the payment module
 * (Module 4). The dashboard binds to it as an optional, dynamic reference and shows revenue as not
 * available without it.
 */
public interface PaymentSummaryProvider {

	/** Totals of the payments and refunds made between the two dates, inclusive. */
	PaymentSummary summarise(LocalDate from, LocalDate to);
}

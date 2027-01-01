package com.masai.service;

import java.time.LocalDate;

import com.masai.dto.PaymentSummary;

/**
 * Module 5 - REQUIRED interface: "how much was collected and refunded?".
 *
 * Payments belong to Module 4, which registers the implementation. Without one the dashboard shows
 * revenue as not available.
 */
public interface PaymentSummaryProvider {

	/** Totals of the payments and refunds made between the two dates, inclusive. */
	PaymentSummary summarise(LocalDate from, LocalDate to);
}

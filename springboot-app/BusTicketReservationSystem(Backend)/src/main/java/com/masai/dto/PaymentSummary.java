package com.masai.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Payments collected and refunded in a period, in RM (supplied by Module 4). */
public record PaymentSummary(BigDecimal collected, BigDecimal refunded) {

	@JsonProperty("net")
	public BigDecimal net() {
		return collected.subtract(refunded);
	}
}

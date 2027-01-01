package com.bookmybus.api.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/** Payments collected and refunded in a period, in RM (supplied by the payment module, Module 4). */
public record PaymentSummary(BigDecimal collected, BigDecimal refunded) implements Serializable {

	public BigDecimal net() {
		return collected.subtract(refunded);
	}
}

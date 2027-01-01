package com.masai.dto;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Module 5 - key figures of the trips between two dates (inclusive). Seats count only trips that were
 * not cancelled. payments is null until Module 4 supplies a {@link com.masai.service.PaymentSummaryProvider};
 * averageRating is null when nobody left a review.
 */
public record OperationsDashboard(LocalDate from, LocalDate to, int trips, int cancelledTrips, int delayedTrips,
		int seatsOffered, int seatsSold, PaymentSummary payments, int reviews, Double averageRating,
		long unresolvedComplaints, List<RouteLoad> routes) {

	@JsonProperty("seatsFilledPercent")
	public double seatsFilledPercent() {
		return seatsOffered == 0 ? 0 : 100.0 * seatsSold / seatsOffered;
	}

	@JsonProperty("cancellationRatePercent")
	public double cancellationRatePercent() {
		return trips == 0 ? 0 : 100.0 * cancelledTrips / trips;
	}
}

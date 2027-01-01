package com.bookmybus.api.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * Module 5 - key figures of the trips between two dates (inclusive). Seats count only trips that
 * were not cancelled. payments is null when the payment module (Module 4) is not installed;
 * averageRating is null when nobody left a review.
 */
public record OperationsDashboard(LocalDate from, LocalDate to, int trips, int cancelledTrips, int delayedTrips,
		int seatsOffered, int seatsSold, PaymentSummary payments, int reviews, Double averageRating,
		int unresolvedComplaints, List<RouteLoad> routes) implements Serializable {

	public double seatsFilledPercent() {
		return seatsOffered == 0 ? 0 : 100.0 * seatsSold / seatsOffered;
	}

	public double cancellationRatePercent() {
		return trips == 0 ? 0 : 100.0 * cancelledTrips / trips;
	}
}

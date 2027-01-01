package com.masai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Module 5 - how full one route's trips were. Cancelled trips are not counted. */
public record RouteLoad(String route, int trips, int seatsOffered, int seatsSold) {

	@JsonProperty("filledPercent")
	public double filledPercent() {
		return seatsOffered == 0 ? 0 : 100.0 * seatsSold / seatsOffered;
	}
}

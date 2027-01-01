package com.bookmybus.api.dto;

import java.io.Serializable;

/**
 * Module 5 - a driver's performance over the scoring window. averageRating, onTimePercent and
 * score are null when there is nothing to base them on. A provisional score has too few reviews
 * to be relied on.
 */
public record DriverScore(Long driverId, String driverName, int reviews, Double averageRating, int tripsRun,
		Double onTimePercent, Integer score, boolean provisional) implements Serializable {
}

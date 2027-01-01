package com.masai.dto;

/**
 * Module 5 - a driver's performance over the scoring window. averageRating, onTimePercent and score
 * are null when there is nothing to base them on. A provisional score has too few reviews to rely on.
 */
public record DriverScore(Integer driverId, String driverName, long reviews, Double averageRating, int tripsRun,
		Double onTimePercent, Integer score, boolean provisional) {
}

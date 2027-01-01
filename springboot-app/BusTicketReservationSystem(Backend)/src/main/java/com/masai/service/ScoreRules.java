package com.masai.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.masai.config.FeedbackProperties;
import com.masai.dto.DriverScore;
import com.masai.model.Driver;
import com.masai.model.Trip;
import com.masai.model.TripStatus;

/**
 * Module 5 - turns reviews and punctuality into one score from 0 to 100:
 * weight x (average driver rating as a percentage) + (100 - weight) x (percentage of trips on time).
 * When only one of the two is known, that one is the whole score.
 */
@Component
public class ScoreRules {

	private final FeedbackProperties properties;

	public ScoreRules(FeedbackProperties properties) {
		this.properties = properties;
	}

	public DriverScore score(Driver driver, long reviews, Double averageRating, List<Trip> trips) {
		List<Trip> run = trips.stream()
				.filter(t -> t.getStatus() == TripStatus.DEPARTED || t.getStatus() == TripStatus.COMPLETED).toList();
		long onTime = run.stream().filter(t -> t.getDelayMinutes() == null
				|| t.getDelayMinutes() <= properties.getOnTimeThresholdMinutes()).count();
		Double onTimePercent = run.isEmpty() ? null : 100.0 * onTime / run.size();
		Double ratingPercent = averageRating == null ? null : averageRating * 10;

		Integer score = null;
		if (ratingPercent != null && onTimePercent != null) {
			int weight = properties.getRatingWeightPercent();
			score = (int) Math.round((ratingPercent * weight + onTimePercent * (100 - weight)) / 100);
		} else if (ratingPercent != null) {
			score = (int) Math.round(ratingPercent);
		} else if (onTimePercent != null) {
			score = (int) Math.round(onTimePercent);
		}
		return new DriverScore(driver.getDriverId(), driver.getFullName(), reviews, averageRating, run.size(),
				onTimePercent, score, reviews < properties.getMinimumReviews());
	}
}

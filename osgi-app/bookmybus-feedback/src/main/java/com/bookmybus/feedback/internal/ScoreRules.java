package com.bookmybus.feedback.internal;

import java.util.List;

import com.bookmybus.api.dto.DriverScore;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.Trip;
import com.bookmybus.api.model.TripStatus;

/**
 * Turns reviews and punctuality into one score from 0 to 100:
 * weight x (average driver rating as a percentage) + (100 - weight) x (percentage of trips on time).
 * When only one of the two is known, that one is the whole score.
 */
public final class ScoreRules {

	private ScoreRules() {
	}

	public static DriverScore score(Driver driver, FeedbackDao.Rating rating, List<Trip> trips, Settings settings) {
		List<Trip> run = trips.stream()
				.filter(t -> t.getStatus() == TripStatus.DEPARTED || t.getStatus() == TripStatus.COMPLETED).toList();
		long onTime = run.stream().filter(t -> t.getDelayMinutes() <= settings.onTimeThresholdMinutes()).count();
		Double onTimePercent = run.isEmpty() ? null : 100.0 * onTime / run.size();
		Double ratingPercent = rating.average() == null ? null : rating.average() * 10;

		Integer score = null;
		if (ratingPercent != null && onTimePercent != null) {
			int weight = settings.ratingWeightPercent();
			score = (int) Math.round((ratingPercent * weight + onTimePercent * (100 - weight)) / 100);
		} else if (ratingPercent != null) {
			score = (int) Math.round(ratingPercent);
		} else if (onTimePercent != null) {
			score = (int) Math.round(onTimePercent);
		}
		return new DriverScore(driver.getDriverId(), driver.getFullName(), rating.reviews(), rating.average(),
				run.size(), onTimePercent, score, rating.reviews() < settings.minimumReviews());
	}
}

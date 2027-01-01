package com.bookmybus.feedback.internal;

import java.time.Clock;

/**
 * Module 5 settings, taken from the OSGi configuration (PID com.bookmybus.feedback).
 * The clock fixes "now" in Malaysian time (and lets tests freeze it).
 */
public record Settings(boolean requireBoardingCheck, int reminderHoursBefore, int reminderCheckMinutes,
		int scoreWindowDays, int ratingWeightPercent, int onTimeThresholdMinutes, int minimumReviews, Clock clock) {
}

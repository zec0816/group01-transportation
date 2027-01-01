package com.masai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

/** Module 5 - externalised settings, bound from application.properties (prefix bookmybus.feedback). */
@ConfigurationProperties(prefix = "bookmybus.feedback")
@Getter
@Setter
public class FeedbackProperties {

	/** Accept reviews only from passengers who boarded the trip. */
	private boolean requireBoardingCheck = true;

	/** Hours before departure that a trip reminder is due. */
	private int reminderHoursBefore = 24;

	/** Days of reviews and trips a driver score covers. */
	private int scoreWindowDays = 90;

	/** Weight of passenger ratings in the driver score; punctuality gets the rest. */
	private int ratingWeightPercent = 70;

	/** A trip delayed by at most this many minutes counts as on time. */
	private int onTimeThresholdMinutes = 15;

	/** Below this many reviews a driver score is provisional. */
	private int minimumReviews = 3;
}

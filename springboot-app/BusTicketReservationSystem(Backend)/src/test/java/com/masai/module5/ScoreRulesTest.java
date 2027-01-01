package com.masai.module5;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.masai.config.FeedbackProperties;
import com.masai.dto.DriverScore;
import com.masai.model.ComplaintStatus;
import com.masai.model.Driver;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.service.ScoreRules;

/** Module 5 - unit tests of the driver score formula and the complaint workflow. */
class ScoreRulesTest {

	private final ScoreRules rules = new ScoreRules(new FeedbackProperties());

	private static Trip trip(TripStatus status, int delay) {
		Trip trip = new Trip();
		trip.setStatus(status);
		trip.setDelayMinutes(delay);
		return trip;
	}

	@Test
	@DisplayName("Score is 70% ratings and 30% trips on time; 15 minutes late still counts as on time")
	void combinesRatingsAndPunctuality() {
		DriverScore score = rules.score(new Driver(), 3, 8.0, List.of(trip(TripStatus.COMPLETED, 0),
				trip(TripStatus.DEPARTED, 15), trip(TripStatus.COMPLETED, 16), trip(TripStatus.CANCELLED, 0),
				trip(TripStatus.SCHEDULED, 0)));
		assertThat(score.tripsRun()).isEqualTo(3);
		assertThat(score.score()).isEqualTo(76); // 0.7 x 80 + 0.3 x 66.67
		assertThat(score.provisional()).isFalse();
	}

	@Test
	@DisplayName("When only one figure is known it is the whole score; with neither there is no score")
	void handlesMissingData() {
		assertThat(rules.score(new Driver(), 1, 9.0, List.of()).score()).isEqualTo(90);
		assertThat(rules.score(new Driver(), 0, null, List.of(trip(TripStatus.COMPLETED, 0))).score()).isEqualTo(100);
		DriverScore none = rules.score(new Driver(), 0, null, List.of());
		assertThat(none.score()).isNull();
		assertThat(none.provisional()).isTrue();
	}

	@Test
	@DisplayName("Complaints follow OPEN, IN_PROGRESS, RESOLVED, CLOSED and can be reopened once resolved")
	void complaintWorkflow() {
		assertThat(ComplaintStatus.OPEN.canMoveTo(ComplaintStatus.IN_PROGRESS)).isTrue();
		assertThat(ComplaintStatus.OPEN.canMoveTo(ComplaintStatus.CLOSED)).isFalse();
		assertThat(ComplaintStatus.RESOLVED.canMoveTo(ComplaintStatus.IN_PROGRESS)).isTrue();
		assertThat(ComplaintStatus.CLOSED.canMoveTo(ComplaintStatus.IN_PROGRESS)).isFalse();
	}
}

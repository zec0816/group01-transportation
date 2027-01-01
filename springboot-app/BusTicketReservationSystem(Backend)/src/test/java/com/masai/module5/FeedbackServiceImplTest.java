package com.masai.module5;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.masai.config.FeedbackProperties;
import com.masai.dto.FeedbackRequest;
import com.masai.dto.FeedbackUpdateRequest;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.CurrentUserSession;
import com.masai.model.Driver;
import com.masai.model.Feedback;
import com.masai.model.NotificationType;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.model.User;
import com.masai.repository.FeedbackDao;
import com.masai.repository.TripRepo;
import com.masai.repository.UserRepo;
import com.masai.service.AccessGuard;
import com.masai.service.IFeedbackServiceImpl;
import com.masai.service.NotificationService;
import com.masai.service.PassengerGuard;
import com.masai.service.TripBoardingProvider;

/** Module 5 - unit tests of the review rules; repositories and other modules are mocked. */
class FeedbackServiceImplTest {

	private static final String KEY = "siti-key";
	private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 9, 0);

	private final FeedbackDao feedbackDao = mock(FeedbackDao.class);
	private final TripRepo tripRepo = mock(TripRepo.class);
	private final TripBoardingProvider boarding = mock(TripBoardingProvider.class);
	private final NotificationService notifications = mock(NotificationService.class);
	private final AccessGuard accessGuard = mock(AccessGuard.class);
	private final UserRepo userRepo = mock(UserRepo.class);
	private final FeedbackProperties properties = new FeedbackProperties();
	private final Trip trip = new Trip();
	private IFeedbackServiceImpl service;

	@BeforeEach
	void setUp() throws Exception {
		ZoneId malaysia = ZoneId.of("Asia/Kuala_Lumpur");
		service = new IFeedbackServiceImpl(feedbackDao, tripRepo, boarding, notifications,
				new PassengerGuard(accessGuard, userRepo), accessGuard, properties,
				Clock.fixed(NOW.atZone(malaysia).toInstant(), malaysia));
		User siti = new User();
		siti.setUserLoginId(7);
		siti.setFirstName("Siti");
		siti.setLastName("Aminah");
		when(accessGuard.requireLogin(eq(KEY), anyString()))
				.thenReturn(new CurrentUserSession(7, "Siti  Aminah", KEY, NOW));
		when(userRepo.findById(7)).thenReturn(Optional.of(siti));
		trip.setTripId(1);
		trip.setDriver(new Driver());
		trip.setStatus(TripStatus.COMPLETED);
		when(tripRepo.findById(1)).thenReturn(Optional.of(trip));
		when(boarding.hasBoarded(7, trip)).thenReturn(true);
		when(feedbackDao.save(any(Feedback.class))).thenAnswer(call -> call.getArgument(0));
	}

	private static FeedbackRequest review() {
		return new FeedbackRequest(1, 9, 8, 10, "  Smooth ride ");
	}

	@Test
	@DisplayName("A boarded passenger's review is saved with the trip's driver")
	void savesReview() throws Exception {
		Feedback saved = service.addFeedback(review(), KEY);
		assertThat(saved.getDriver()).isSameAs(trip.getDriver());
		assertThat(saved.getPassengerName()).isEqualTo("Siti Aminah");
		assertThat(saved.getComments()).isEqualTo("Smooth ride");
		assertThat(saved.getCreatedAt()).isEqualTo(NOW);
	}

	@Test
	@DisplayName("A review is refused before departure, without boarding, or twice for one trip")
	void refusesInvalidReviews() throws Exception {
		trip.setStatus(TripStatus.SCHEDULED);
		assertThatThrownBy(() -> service.addFeedback(review(), KEY)).isInstanceOf(FeedbackException.class)
				.hasMessageContaining("only after it has departed");

		trip.setStatus(TripStatus.DEPARTED);
		when(boarding.hasBoarded(7, trip)).thenReturn(false);
		assertThatThrownBy(() -> service.addFeedback(review(), KEY)).hasMessageContaining("did not board");

		when(boarding.hasBoarded(7, trip)).thenReturn(true);
		when(feedbackDao.existsByUserIdAndTrip_TripId(7, 1)).thenReturn(true);
		assertThatThrownBy(() -> service.addFeedback(review(), KEY)).hasMessageContaining("already reviewed");
		verify(feedbackDao, never()).save(any(Feedback.class));
	}

	@Test
	@DisplayName("The boarding check can be switched off in the settings")
	void boardingCheckCanBeOff() throws Exception {
		when(boarding.hasBoarded(7, trip)).thenReturn(false);
		properties.setRequireBoardingCheck(false);
		assertThat(service.addFeedback(review(), KEY)).isNotNull();
	}

	@Test
	@DisplayName("Only the author can edit, and fields that are not sent are kept")
	void editRules() throws Exception {
		Feedback old = new Feedback();
		old.setUserId(7);
		old.setDriverRating(9);
		old.setComments("Good");
		when(feedbackDao.findById(5)).thenReturn(Optional.of(old));
		Feedback edited = service.updateFeedback(5, new FeedbackUpdateRequest(null, null, 10, null), KEY);
		assertThat(edited.getDriverRating()).isEqualTo(9);
		assertThat(edited.getOverallRating()).isEqualTo(10);
		assertThat(edited.getComments()).isEqualTo("Good");

		old.setUserId(8);
		assertThatThrownBy(() -> service.updateFeedback(5, new FeedbackUpdateRequest(1, 1, 1, "x"), KEY))
				.hasMessageContaining("Only the author");
	}

	@Test
	@DisplayName("Staff cannot write reviews, even when their session id matches a passenger")
	void staffCannotReview() throws Exception {
		when(accessGuard.requireLogin(eq("admin-key"), anyString()))
				.thenReturn(new CurrentUserSession(7, "admin", "admin-key", NOW));
		assertThatThrownBy(() -> service.addFeedback(review(), "admin-key")).isInstanceOf(UserException.class)
				.hasMessageContaining("Only passengers");
	}

	@Test
	@DisplayName("Replying notifies the author")
	void replyNotifiesAuthor() throws Exception {
		Feedback feedback = new Feedback();
		feedback.setUserId(7);
		feedback.setTrip(trip);
		when(feedbackDao.findById(5)).thenReturn(Optional.of(feedback));
		assertThat(service.replyToFeedback(5, " Thank you ", "admin-key").getReply()).isEqualTo("Thank you");
		verify(notifications).send(7, NotificationType.FEEDBACK_REPLY,
				"The operator replied to your review of trip #1: Thank you");
	}
}

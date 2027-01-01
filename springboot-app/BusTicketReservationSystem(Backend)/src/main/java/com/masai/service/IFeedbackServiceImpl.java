package com.masai.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.config.FeedbackProperties;
import com.masai.dto.FeedbackRequest;
import com.masai.dto.FeedbackUpdateRequest;
import com.masai.dto.ReviewableTrip;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Feedback;
import com.masai.model.NotificationType;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.model.User;
import com.masai.repository.FeedbackDao;
import com.masai.repository.TripRepo;

@Service
@Transactional(rollbackFor = Exception.class)
public class IFeedbackServiceImpl implements IFeedbackService {

	private static final List<TripStatus> RUN = List.of(TripStatus.DEPARTED, TripStatus.COMPLETED);

	private final FeedbackDao feedbackDao;
	private final TripRepo tripRepo;
	private final TripBoardingProvider boardingProvider;
	private final NotificationService notificationService;
	private final PassengerGuard passengerGuard;
	private final AccessGuard accessGuard;
	private final FeedbackProperties properties;
	private final Clock clock;

	public IFeedbackServiceImpl(FeedbackDao feedbackDao, TripRepo tripRepo, TripBoardingProvider boardingProvider,
			NotificationService notificationService, PassengerGuard passengerGuard, AccessGuard accessGuard,
			FeedbackProperties properties, Clock clock) {
		this.feedbackDao = feedbackDao;
		this.tripRepo = tripRepo;
		this.boardingProvider = boardingProvider;
		this.notificationService = notificationService;
		this.passengerGuard = passengerGuard;
		this.accessGuard = accessGuard;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ReviewableTrip> reviewableTrips(String key) throws UserException {
		Integer userId = passengerGuard.requirePassenger(key, "give feedback").getUserLoginId();
		return tripRepo.findAllByOrderByDepartureTimeDesc().stream().filter(t -> RUN.contains(t.getStatus()))
				.filter(t -> mayReview(userId, t))
				.filter(t -> !feedbackDao.existsByUserIdAndTrip_TripId(userId, t.getTripId()))
				.map(t -> new ReviewableTrip(t.getTripId(),
						t.getRoute().getRouteFrom() + " to " + t.getRoute().getRouteTo(), t.getDepartureTime(),
						t.getDriver().getFullName()))
				.toList();
	}

	@Override
	public Feedback addFeedback(FeedbackRequest request, String key) throws FeedbackException, UserException {
		User passenger = passengerGuard.requirePassenger(key, "give feedback");
		Trip trip = tripRepo.findById(request.tripId()).orElseThrow(
				() -> new FeedbackException("Trip with id " + request.tripId() + " does not exist"));
		if (!RUN.contains(trip.getStatus())) {
			throw new FeedbackException("Trip " + trip.getTripId() + " is " + trip.getStatus()
					+ "; it can be reviewed only after it has departed");
		}
		if (!mayReview(passenger.getUserLoginId(), trip)) {
			throw new FeedbackException("You did not board trip " + trip.getTripId()
					+ "; only passengers who travelled can review it");
		}
		if (feedbackDao.existsByUserIdAndTrip_TripId(passenger.getUserLoginId(), trip.getTripId())) {
			throw new FeedbackException("You have already reviewed trip " + trip.getTripId()
					+ "; edit that review instead");
		}
		Feedback feedback = new Feedback();
		feedback.setUserId(passenger.getUserLoginId());
		feedback.setPassengerName(PassengerGuard.fullName(passenger));
		feedback.setTrip(trip);
		feedback.setDriver(trip.getDriver());
		feedback.setDriverRating(request.driverRating());
		feedback.setServiceRating(request.serviceRating());
		feedback.setOverallRating(request.overallRating());
		feedback.setComments(blankToNull(request.comments()));
		feedback.setCreatedAt(now());
		return feedbackDao.save(feedback);
	}

	@Override
	public Feedback updateFeedback(Integer feedbackId, FeedbackUpdateRequest request, String key)
			throws FeedbackException, UserException {
		User passenger = passengerGuard.requirePassenger(key, "edit feedback");
		Feedback feedback = findFeedback(feedbackId);
		if (!feedback.getUserId().equals(passenger.getUserLoginId())) {
			throw new FeedbackException("Only the author can edit feedback " + feedbackId);
		}
		if (request.driverRating() != null) feedback.setDriverRating(request.driverRating());
		if (request.serviceRating() != null) feedback.setServiceRating(request.serviceRating());
		if (request.overallRating() != null) feedback.setOverallRating(request.overallRating());
		if (request.comments() != null) feedback.setComments(blankToNull(request.comments()));
		feedback.setUpdatedAt(now());
		return feedbackDao.save(feedback);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Feedback> myFeedback(String key) throws UserException {
		return feedbackDao.findByUserIdOrderByCreatedAtDescFeedbackIdDesc(
				passengerGuard.requirePassenger(key, "view feedback").getUserLoginId());
	}

	@Override
	@Transactional(readOnly = true)
	public List<Feedback> viewAllFeedback(Integer tripId, Integer driverId, boolean unansweredOnly, String key)
			throws UserException {
		accessGuard.requireStaff(key, "view all feedback");
		return feedbackDao.findAllByOrderByCreatedAtDescFeedbackIdDesc().stream()
				.filter(f -> tripId == null || tripId.equals(f.getTrip().getTripId()))
				.filter(f -> driverId == null || driverId.equals(f.getDriver().getDriverId()))
				.filter(f -> !unansweredOnly || f.getReply() == null)
				.toList();
	}

	@Override
	public Feedback replyToFeedback(Integer feedbackId, String reply, String key)
			throws FeedbackException, UserException {
		accessGuard.requireStaff(key, "reply to feedback");
		Feedback feedback = findFeedback(feedbackId);
		feedback.setReply(reply.trim());
		feedback.setRepliedAt(now());
		Feedback saved = feedbackDao.save(feedback);
		notificationService.send(saved.getUserId(), NotificationType.FEEDBACK_REPLY,
				"The operator replied to your review of trip #" + saved.getTrip().getTripId() + ": " + saved.getReply());
		return saved;
	}

	private boolean mayReview(Integer userId, Trip trip) {
		return !properties.isRequireBoardingCheck() || boardingProvider.hasBoarded(userId, trip);
	}

	private Feedback findFeedback(Integer feedbackId) throws FeedbackException {
		return feedbackDao.findById(feedbackId)
				.orElseThrow(() -> new FeedbackException("Feedback with id " + feedbackId + " does not exist"));
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.trim();
	}

	private LocalDateTime now() {
		return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
	}
}

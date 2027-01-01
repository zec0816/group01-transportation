package com.masai.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.dto.OperationsDashboard;
import com.masai.dto.RouteLoad;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.ComplaintStatus;
import com.masai.model.Feedback;
import com.masai.model.ReportFormat;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.report.ReportWriter;
import com.masai.repository.ComplaintRepo;
import com.masai.repository.FeedbackDao;
import com.masai.repository.TripRepo;

@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

	private static final int DEFAULT_DAYS = 30;

	private final TripRepo tripRepo;
	private final FeedbackDao feedbackDao;
	private final ComplaintRepo complaintRepo;
	private final ObjectProvider<PaymentSummaryProvider> paymentProvider;
	private final AccessGuard accessGuard;
	private final Clock clock;

	/** ObjectProvider makes Module 4 optional: the application starts without it. */
	public DashboardServiceImpl(TripRepo tripRepo, FeedbackDao feedbackDao, ComplaintRepo complaintRepo,
			ObjectProvider<PaymentSummaryProvider> paymentProvider, AccessGuard accessGuard, Clock clock) {
		this.tripRepo = tripRepo;
		this.feedbackDao = feedbackDao;
		this.complaintRepo = complaintRepo;
		this.paymentProvider = paymentProvider;
		this.accessGuard = accessGuard;
		this.clock = clock;
	}

	@Override
	public OperationsDashboard getDashboard(LocalDate from, LocalDate to, String key)
			throws FeedbackException, UserException {
		accessGuard.requireStaff(key, "view the operations dashboard");
		LocalDate end = to == null ? LocalDate.now(clock) : to;
		LocalDate start = from == null ? end.minusDays(DEFAULT_DAYS) : from;
		if (end.isBefore(start)) {
			throw new FeedbackException("The end date " + end + " is before the start date " + start);
		}
		int trips = 0;
		int cancelled = 0;
		int delayed = 0;
		int offered = 0;
		int sold = 0;
		Map<String, RouteLoad> routes = new TreeMap<>();
		for (Trip trip : tripRepo.findAllByOrderByDepartureTimeDesc()) {
			if (!within(trip.getServiceDate(), start, end)) {
				continue;
			}
			trips++;
			if (trip.getStatus() == TripStatus.CANCELLED) {
				cancelled++;
				continue;
			}
			if (trip.getDelayMinutes() != null && trip.getDelayMinutes() > 0) {
				delayed++;
			}
			int seats = trip.getTotalSeats() == null ? 0 : trip.getTotalSeats();
			offered += seats;
			sold += trip.getBookedSeats();
			String route = trip.getRoute().getRouteFrom() + " to " + trip.getRoute().getRouteTo();
			routes.merge(route, new RouteLoad(route, 1, seats, trip.getBookedSeats()),
					(a, b) -> new RouteLoad(route, a.trips() + b.trips(), a.seatsOffered() + b.seatsOffered(),
							a.seatsSold() + b.seatsSold()));
		}
		List<Feedback> reviews = feedbackDao.findAllByOrderByCreatedAtDescFeedbackIdDesc().stream()
				.filter(f -> within(f.getCreatedAt().toLocalDate(), start, end)).toList();
		Double rating = reviews.isEmpty() ? null
				: reviews.stream().mapToInt(Feedback::getOverallRating).average().getAsDouble();
		PaymentSummaryProvider payments = paymentProvider.getIfAvailable();
		return new OperationsDashboard(start, end, trips, cancelled, delayed, offered, sold,
				payments == null ? null : payments.summarise(start, end), reviews.size(), rating,
				complaintRepo.countByStatusIn(List.of(ComplaintStatus.OPEN, ComplaintStatus.IN_PROGRESS)),
				List.copyOf(routes.values()));
	}

	@Override
	public byte[] exportReport(LocalDate from, LocalDate to, ReportFormat format, String key)
			throws FeedbackException, UserException {
		OperationsDashboard dashboard = getDashboard(from, to, key);
		return format == ReportFormat.CSV ? ReportWriter.csv(dashboard) : ReportWriter.pdf(dashboard);
	}

	private static boolean within(LocalDate date, LocalDate from, LocalDate to) {
		return date != null && !date.isBefore(from) && !date.isAfter(to);
	}
}

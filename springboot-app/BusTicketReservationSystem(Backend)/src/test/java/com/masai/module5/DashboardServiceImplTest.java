package com.masai.module5;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import com.masai.dto.OperationsDashboard;
import com.masai.dto.PaymentSummary;
import com.masai.exception.FeedbackException;
import com.masai.model.Feedback;
import com.masai.model.ReportFormat;
import com.masai.model.Route;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.repository.ComplaintRepo;
import com.masai.repository.FeedbackDao;
import com.masai.repository.TripRepo;
import com.masai.service.AccessGuard;
import com.masai.service.DashboardServiceImpl;
import com.masai.service.PaymentSummaryProvider;

/** Module 5 - unit tests of the dashboard figures and the exported files. */
class DashboardServiceImplTest {

	private static final LocalDate TODAY = LocalDate.of(2027, 1, 4);

	private final TripRepo tripRepo = mock(TripRepo.class);
	private final FeedbackDao feedbackDao = mock(FeedbackDao.class);
	private final ComplaintRepo complaintRepo = mock(ComplaintRepo.class);
	@SuppressWarnings("unchecked")
	private final ObjectProvider<PaymentSummaryProvider> payments = mock(ObjectProvider.class);
	private DashboardServiceImpl service;

	@BeforeEach
	void setUp() {
		ZoneId malaysia = ZoneId.of("Asia/Kuala_Lumpur");
		service = new DashboardServiceImpl(tripRepo, feedbackDao, complaintRepo, payments, mock(AccessGuard.class),
				Clock.fixed(TODAY.atTime(9, 0).atZone(malaysia).toInstant(), malaysia));
		when(tripRepo.findAllByOrderByDepartureTimeDesc()).thenReturn(List.of(
				trip(TODAY, TripStatus.SCHEDULED, 0, 10), trip(TODAY.minusDays(1), TripStatus.COMPLETED, 20, 30),
				trip(TODAY.minusDays(2), TripStatus.CANCELLED, 0, 15), trip(TODAY.minusDays(60), TripStatus.COMPLETED, 0, 40)));
		Feedback review = new Feedback();
		review.setOverallRating(8);
		review.setCreatedAt(TODAY.atTime(8, 0));
		when(feedbackDao.findAllByOrderByCreatedAtDescFeedbackIdDesc()).thenReturn(List.of(review));
		when(complaintRepo.countByStatusIn(any())).thenReturn(2L);
	}

	private static Trip trip(LocalDate date, TripStatus status, int delay, int sold) {
		Trip trip = new Trip();
		trip.setRoute(new Route(1, "Kuala Lumpur", "Penang, \"Sungai Nibong\"", 355, null));
		trip.setServiceDate(date);
		trip.setStatus(status);
		trip.setDelayMinutes(delay);
		trip.setTotalSeats(40);
		trip.setAvailableSeats(40 - sold);
		return trip;
	}

	@Test
	@DisplayName("Defaults to the last 30 days; cancelled trips are left out of seats filled")
	void calculatesFigures() throws Exception {
		OperationsDashboard d = service.getDashboard(null, null, "admin-key");
		assertThat(d.trips()).isEqualTo(3);
		assertThat(d.cancellationRatePercent()).isBetween(33.3, 33.4);
		assertThat(d.delayedTrips()).isEqualTo(1);
		assertThat(d.seatsFilledPercent()).isEqualTo(50.0); // 40 of 80
		assertThat(d.averageRating()).isEqualTo(8.0);
		assertThat(d.unresolvedComplaints()).isEqualTo(2);
		assertThat(d.payments()).isNull();
	}

	@Test
	@DisplayName("Shows revenue as soon as Module 4 supplies it")
	void showsRevenue() throws Exception {
		when(payments.getIfAvailable())
				.thenReturn((from, to) -> new PaymentSummary(new BigDecimal("500.00"), new BigDecimal("45.50")));
		assertThat(service.getDashboard(null, null, "admin-key").payments().net()).isEqualByComparingTo("454.50");
	}

	@Test
	@DisplayName("An empty period gives zeros and a reversed period is refused")
	void edgeCases() throws Exception {
		OperationsDashboard d = service.getDashboard(TODAY.minusYears(2), TODAY.minusYears(1), "admin-key");
		assertThat(d.seatsFilledPercent()).isZero();
		assertThat(d.averageRating()).isNull();
		assertThatThrownBy(() -> service.getDashboard(TODAY, TODAY.minusDays(1), "admin-key"))
				.isInstanceOf(FeedbackException.class);
	}

	@Test
	@DisplayName("CSV and PDF files hold the same figures")
	void exportsFiles() throws Exception {
		String csv = new String(service.exportReport(null, null, ReportFormat.CSV, "admin-key"), StandardCharsets.UTF_8);
		assertThat(csv).contains("Seats filled (%),50.0\r\n")
				.contains("\"Kuala Lumpur to Penang, \"\"Sungai Nibong\"\"\",2,80,40,50.0");
		String pdf = new String(service.exportReport(null, null, ReportFormat.PDF, "admin-key"),
				StandardCharsets.ISO_8859_1);
		assertThat(pdf).startsWith("%PDF-1.4").endsWith("%%EOF\n").contains("50.0");
	}
}

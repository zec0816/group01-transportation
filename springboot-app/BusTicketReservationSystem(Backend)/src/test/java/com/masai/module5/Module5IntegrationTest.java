package com.masai.module5;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.masai.event.BookingConfirmedEvent;
import com.masai.model.CurrentUserSession;
import com.masai.model.Trip;
import com.masai.repository.NotificationRepo;
import com.masai.repository.SessionRepo;
import com.masai.repository.TripRepo;
import com.masai.repository.UserRepo;

/**
 * Module 5 - Feedback, Notifications & Operations Analytics: end-to-end API test cases.
 *
 * Runs the real Spring Boot context against its own in-memory H2 database, filled with the demo
 * data (which is tested along the way). Test cases run in order and build on each other.
 */
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:module5;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,VALUE",
		"bookmybus.feedback.demo-data=true",
		"bookmybus.feedback.reminder-hours-before=48" })
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class Module5IntegrationTest {

	private static final String ADMIN = "m5-admin";
	private static final String SITI = "m5-siti";
	private static final String RAJU = "m5-raju";
	private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));

	@Autowired
	private MockMvc mvc;
	@Autowired
	private SessionRepo sessionRepo;
	@Autowired
	private UserRepo userRepo;
	@Autowired
	private TripRepo tripRepo;
	@Autowired
	private NotificationRepo notificationRepo;
	@Autowired
	private ApplicationEventPublisher publisher;

	private int sitiTrip;
	private int rajuTrip;

	@BeforeEach
	void setUp() {
		if (sessionRepo.findByUuid(ADMIN) == null) {
			sessionRepo.save(new CurrentUserSession(1, "admin", ADMIN, LocalDateTime.now()));
			sessionRepo.save(new CurrentUserSession(id("siti"), "Siti  Aminah", SITI, LocalDateTime.now()));
			sessionRepo.save(new CurrentUserSession(id("raju"), "Raju  Kumar", RAJU, LocalDateTime.now()));
		}
		sitiTrip = tomorrowsTrip("Penang");
		rajuTrip = tomorrowsTrip("Melaka");
	}

	private Integer id(String userName) {
		return userRepo.findByUserName(userName).getUserLoginId();
	}

	private int tomorrowsTrip(String destination) {
		return tripRepo.findAll().stream().filter(t -> TODAY.plusDays(1).equals(t.getServiceDate()))
				.filter(t -> destination.equals(t.getRoute().getRouteTo())).map(Trip::getTripId).findFirst().orElseThrow();
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String key, String body) throws Exception {
		return mvc.perform(request.param("key", key).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions view(String path, String key) throws Exception {
		return mvc.perform(get(path).param("key", key));
	}

	private String review(int tripId, int driver, int service, int overall) {
		return """
				{"tripId":%d,"driverRating":%d,"serviceRating":%d,"overallRating":%d,"comments":"Smooth ride"}"""
				.formatted(tripId, driver, service, overall);
	}

	@Test
	@Order(1)
	@DisplayName("TC01 A passenger cannot use the staff functions, and staff cannot write reviews")
	void tc01_accessControl() throws Exception {
		for (String path : new String[] { "/feedback", "/complaints", "/analytics/driver-scores", "/analytics/dashboard" }) {
			view(path, SITI).andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message", containsString("Only Admin or Operator")));
		}
		send(post("/feedback"), ADMIN, review(sitiTrip, 9, 9, 9)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Only passengers")));
		view("/notifications", "not-a-key").andExpect(status().isBadRequest());
	}

	@Test
	@Order(2)
	@DisplayName("TC02 Each booked passenger is reminded once per trip (UC-29)")
	void tc02_reminders() throws Exception {
		mvc.perform(post("/notifications/reminders").param("key", ADMIN)).andExpect(status().isOk())
				.andExpect(jsonPath("$.sent").value(2));
		mvc.perform(post("/notifications/reminders").param("key", ADMIN)).andExpect(jsonPath("$.sent").value(0));
		view("/notifications", SITI).andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].type").value("TRIP_REMINDER"));
	}

	@Test
	@Order(3)
	@DisplayName("TC03 A delay made in Module 2 reaches only that trip's passenger (UC-12, UC-29)")
	void tc03_delayNotice() throws Exception {
		send(put("/trips/" + rajuTrip + "/delay"), ADMIN, "{\"minutes\":30,\"reason\":\"Heavy traffic\"}")
				.andExpect(status().isOk()).andExpect(jsonPath("$.trip.status").value("DELAYED"));
		view("/notifications", RAJU).andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].type").value("TRIP_DELAYED"))
				.andExpect(jsonPath("$[0].message", containsString("Heavy traffic")));
		view("/notifications", SITI).andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	@Order(4)
	@DisplayName("TC04 A booking confirmation event becomes a notification (Module 3 contract)")
	void tc04_bookingConfirmed() throws Exception {
		publisher.publishEvent(new BookingConfirmedEvent(id("raju"), "Your booking is confirmed"));
		view("/notifications", RAJU).andExpect(jsonPath("$[0].type").value("BOOKING_CONFIRMED"));
	}

	@Test
	@Order(5)
	@DisplayName("TC05 A trip cannot be reviewed before it departs (UC-25)")
	void tc05_reviewTooEarly() throws Exception {
		view("/feedback/reviewable-trips", SITI).andExpect(jsonPath("$", hasSize(0)));
		send(post("/feedback"), SITI, review(sitiTrip, 8, 8, 9)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("only after it has departed")));
	}

	@Test
	@Order(6)
	@DisplayName("TC06 A boarded passenger reviews the trip once; others are refused (UC-25)")
	void tc06_submitReview() throws Exception {
		mvc.perform(put("/trips/" + sitiTrip + "/depart").param("key", ADMIN)).andExpect(status().isOk());
		view("/feedback/reviewable-trips", SITI).andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].tripId").value(sitiTrip));

		send(post("/feedback"), SITI, review(sitiTrip, 11, 8, 9)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("between 1 and 10")));
		send(post("/feedback"), RAJU, review(sitiTrip, 8, 8, 9)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("did not board")));
		send(post("/feedback"), SITI, review(sitiTrip, 8, 8, 9)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.driver.fullName").value("Farid Hassan"))
				.andExpect(jsonPath("$.passengerName").value("Siti Aminah"));
		send(post("/feedback"), SITI, review(sitiTrip, 8, 8, 9)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("already reviewed")));
		view("/feedback/reviewable-trips", SITI).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	@Order(7)
	@DisplayName("TC07 Only the author can edit a review (UC-25)")
	void tc07_editReview() throws Exception {
		send(put("/feedback/1"), RAJU, "{\"overallRating\":1}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Only the author")));
		send(put("/feedback/1"), SITI, "{\"overallRating\":10}").andExpect(status().isOk())
				.andExpect(jsonPath("$.overallRating").value(10)).andExpect(jsonPath("$.driverRating").value(8));
	}

	@Test
	@Order(8)
	@DisplayName("TC08 The operator replies and the author is notified (UC-27)")
	void tc08_reply() throws Exception {
		mvc.perform(get("/feedback").param("unanswered", "true").param("key", ADMIN))
				.andExpect(jsonPath("$", hasSize(1)));
		send(put("/feedback/1/reply"), ADMIN, "{\"reply\":\" \"}").andExpect(status().isBadRequest());
		send(put("/feedback/1/reply"), ADMIN, "{\"reply\":\"Thank you\"}").andExpect(status().isOk());
		mvc.perform(get("/feedback").param("unanswered", "true").param("key", ADMIN))
				.andExpect(jsonPath("$", hasSize(0)));
		view("/notifications", SITI).andExpect(jsonPath("$[0].type").value("FEEDBACK_REPLY"));
	}

	@Test
	@Order(9)
	@DisplayName("TC09 Drivers are ranked by ratings and punctuality (UC-26)")
	void tc09_driverScores() throws Exception {
		view("/analytics/driver-scores", ADMIN).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].driverName").value("Farid Hassan"))
				.andExpect(jsonPath("$[0].score").value(86)) // 0.7 x 80 + 0.3 x 100
				.andExpect(jsonPath("$[0].provisional").value(true))
				.andExpect(jsonPath("$[1].score").value(50)); // no reviews, 1 of 2 trips on time
	}

	@Test
	@Order(10)
	@DisplayName("TC10 A complaint follows its workflow and stays private to its owner (UC-28)")
	void tc10_complaints() throws Exception {
		send(post("/complaints"), SITI, "{\"category\":\"DELAY\",\"subject\":\" \",\"description\":\"x\"}")
				.andExpect(status().isBadRequest());
		send(post("/complaints"), SITI, """
				{"tripId":%d,"category":"BUS_CONDITION","subject":"Aircond","description":"Too cold"}""".formatted(sitiTrip))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("OPEN"));
		view("/complaints/1", RAJU).andExpect(status().isBadRequest());
		view("/complaints/1", SITI).andExpect(status().isOk());

		send(put("/complaints/1/status"), ADMIN, "{\"status\":\"CLOSED\"}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("cannot become CLOSED")));
		send(put("/complaints/1/status"), ADMIN, "{\"status\":\"IN_PROGRESS\"}").andExpect(status().isOk());
		send(put("/complaints/1/status"), ADMIN, "{\"status\":\"RESOLVED\"}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("note is required")));
		send(put("/complaints/1/status"), ADMIN, "{\"status\":\"RESOLVED\",\"note\":\"Thermostat replaced\"}")
				.andExpect(status().isOk());
		mvc.perform(get("/complaints").param("status", "RESOLVED").param("key", ADMIN))
				.andExpect(jsonPath("$", hasSize(1)));
		view("/notifications", SITI).andExpect(jsonPath("$[0].message", containsString("Thermostat replaced")));
	}

	@Test
	@Order(11)
	@DisplayName("TC11 Passengers read only their own notifications (UC-29)")
	void tc11_readNotifications() throws Exception {
		Integer sitiNotification = notificationRepo.findByUserIdOrderByCreatedAtDescNotificationIdDesc(id("siti")).get(0)
				.getNotificationId();
		mvc.perform(put("/notifications/" + sitiNotification + "/read").param("key", RAJU))
				.andExpect(status().isBadRequest());
		mvc.perform(put("/notifications/" + sitiNotification + "/read").param("key", SITI)).andExpect(status().isOk())
				.andExpect(jsonPath("$.readAt").isNotEmpty());
		// reminder, reply and two complaint updates were sent; one is already read
		mvc.perform(put("/notifications/read-all").param("key", SITI)).andExpect(jsonPath("$.marked").value(3));
		mvc.perform(get("/notifications").param("unreadOnly", "true").param("key", SITI))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	@Order(12)
	@DisplayName("TC12 The dashboard shows seats filled, cancellation rate and ratings (UC-30)")
	void tc12_dashboard() throws Exception {
		mvc.perform(get("/analytics/dashboard").param("from", TODAY.minusDays(6).toString())
				.param("to", TODAY.plusDays(1).toString()).param("key", ADMIN)).andExpect(status().isOk())
				.andExpect(jsonPath("$.trips").value(7)).andExpect(jsonPath("$.cancelledTrips").value(1))
				.andExpect(jsonPath("$.delayedTrips").value(3))
				.andExpect(jsonPath("$.seatsOffered").value(264)).andExpect(jsonPath("$.seatsSold").value(120))
				.andExpect(jsonPath("$.seatsFilledPercent", closeTo(45.45, 0.01)))
				.andExpect(jsonPath("$.averageRating").value(10.0))
				.andExpect(jsonPath("$.payments").doesNotExist())
				.andExpect(jsonPath("$.routes", hasSize(2)));
		mvc.perform(get("/analytics/dashboard").param("from", TODAY.toString())
				.param("to", TODAY.minusDays(1).toString()).param("key", ADMIN)).andExpect(status().isBadRequest());
	}

	@Test
	@Order(13)
	@DisplayName("TC13 The dashboard is exported as CSV and PDF (UC-30)")
	void tc13_export() throws Exception {
		mvc.perform(get("/analytics/report").param("format", "CSV").param("key", ADMIN)).andExpect(status().isOk())
				.andExpect(header().string("Content-Disposition", containsString("operations-report.csv")))
				.andExpect(content().string(containsString("Trip cancellation rate (%)")));
		mvc.perform(get("/analytics/report").param("format", "PDF").param("key", ADMIN)).andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(content().string(startsWith("%PDF-1.4")));
	}

	@Test
	@Order(14)
	@DisplayName("TC14 A cancellation made in Module 2 reaches the booked passenger (UC-12, UC-29)")
	void tc14_cancelNotice() throws Exception {
		send(put("/trips/" + rajuTrip + "/cancel"), ADMIN, "{\"reason\":\"Bad weather\"}").andExpect(status().isOk());
		view("/notifications", RAJU).andExpect(jsonPath("$[0].type").value("TRIP_CANCELLED"));
	}
}

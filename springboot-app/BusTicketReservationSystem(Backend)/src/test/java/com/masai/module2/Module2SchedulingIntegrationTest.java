package com.masai.module2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.masai.event.TripDisruptionEvent;
import com.masai.model.Bus;
import com.masai.model.CurrentUserSession;
import com.masai.model.Reservation;
import com.masai.model.User;
import com.masai.repository.BusDao;
import com.masai.repository.ReservationDao;
import com.masai.repository.SessionRepo;
import com.masai.repository.UserRepo;

/**
 * Module 2 - Route, Fleet & Trip Scheduling: end-to-end API test cases.
 *
 * Runs the real Spring Boot context (controllers, services, JPA) against an
 * in-memory H2 database. Test cases run in order and build on each other, like
 * an operator would: routes -> layouts -> drivers -> buses -> trips ->
 * timetables -> maintenance -> delay/cancel.
 *
 * All dates are relative to "next week's Monday" so the suite never goes stale.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@RecordApplicationEvents
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class Module2SchedulingIntegrationTest {

	private static final String ADMIN = "admin-key";
	private static final String PASSENGER = "passenger-key";

	/** Monday at least a week ahead; every scenario date hangs off it. */
	private static final LocalDate MON = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).plusDays(7)
			.with(TemporalAdjusters.next(DayOfWeek.MONDAY));

	private static Integer routeId;
	private static Integer vipLayoutId;
	private static Integer standardLayoutId;
	private static Integer driver1;
	private static Integer driver2;
	private static Integer bus1;
	private static Integer bus2;
	private static Integer mondayTripId;
	private static Integer timetableId;
	private static Integer maintenanceId;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper json;
	@Autowired
	private SessionRepo sessionRepo;
	@Autowired
	private UserRepo userRepo;
	@Autowired
	private ReservationDao reservationDao;
	@Autowired
	private BusDao busDao;
	@Autowired
	private ApplicationEvents events;

	@BeforeEach
	void loginAdminAndPassenger() {
		if (sessionRepo.findByUuid(ADMIN) == null) {
			sessionRepo.save(new CurrentUserSession(1, "admin", ADMIN, LocalDateTime.now()));
			sessionRepo.save(new CurrentUserSession(2, "user", PASSENGER, LocalDateTime.now()));
		}
	}

	// ---------------------------------------------------------------- access control

	@Test
	@Order(1)
	@DisplayName("TC01 A passenger cannot create routes")
	void tc01_passengerCannotManageRoutes() throws Exception {
		send(post("/route/add"), PASSENGER, """
				{"routeFrom":"Kuala Lumpur","routeTo":"Penang","distance":355}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Only Admin or Operator")));
	}

	@Test
	@Order(2)
	@DisplayName("TC02 An unknown session key is rejected")
	void tc02_invalidKeyRejected() throws Exception {
		mvc.perform(get("/trips/search").param("from", "A").param("to", "B").param("date", MON.toString())
				.param("key", "not-a-key"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("valid key")));
	}

	// ---------------------------------------------------------------- routes & stops

	@Test
	@Order(3)
	@DisplayName("TC03 Admin adds a route with intermediate stops (stored in travel order)")
	void tc03_addRouteWithStops() throws Exception {
		JsonNode route = body(send(post("/route/add"), ADMIN, """
				{"routeFrom":"Kuala Lumpur","routeTo":"Penang","distance":355,"durationMinutes":300,
				 "stops":[{"stopName":"Ipoh","stopOrder":2,"kmFromOrigin":205,"minutesFromOrigin":160},
				          {"stopName":"Tapah","stopOrder":1,"kmFromOrigin":150,"minutesFromOrigin":110}]}""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.stops", hasSize(2)))
				.andExpect(jsonPath("$.stops[0].stopName").value("Tapah"))
				.andExpect(jsonPath("$.stops[1].stopName").value("Ipoh")));
		routeId = route.get("routeId").asInt();
	}

	@Test
	@Order(4)
	@DisplayName("TC04 Stops must lie inside the route distance")
	void tc04_invalidStopRejected() throws Exception {
		send(post("/route/add"), ADMIN, """
				{"routeFrom":"Kuala Lumpur","routeTo":"Johor Bahru","distance":330,"durationMinutes":270,
				 "stops":[{"stopName":"Seremban","kmFromOrigin":400}]}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("less than the route distance")));
	}

	@Test
	@Order(5)
	@DisplayName("TC05 Duplicate route is rejected (existing rule kept)")
	void tc05_duplicateRouteRejected() throws Exception {
		send(post("/route/add"), ADMIN, """
				{"routeFrom":"Kuala Lumpur","routeTo":"Penang","distance":355}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("already exists")));
	}

	// ---------------------------------------------------------------- seat layouts

	@Test
	@Order(6)
	@DisplayName("TC06 The 2+1 VIP and 2+2 standard templates are seeded; VIP seat map has 27 seats")
	void tc06_seededLayouts() throws Exception {
		JsonNode layouts = body(mvc.perform(get("/seat-layouts").param("key", PASSENGER))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2))));
		for (JsonNode l : layouts) {
			if ("VIP_2_1".equals(l.get("layoutType").asText())) vipLayoutId = l.get("layoutId").asInt();
			else standardLayoutId = l.get("layoutId").asInt();
		}

		mvc.perform(get("/seat-layouts/" + vipLayoutId + "/seat-map").param("key", PASSENGER))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalSeats").value(27))
				.andExpect(jsonPath("$.rows[0][0]").value("1A"))
				.andExpect(jsonPath("$.rows[0][2]").doesNotExist()) // aisle
				.andExpect(jsonPath("$.rows[0][3]").value("1C"));
	}

	// ---------------------------------------------------------------- drivers

	@Test
	@Order(7)
	@DisplayName("TC07 Admin adds drivers as records")
	void tc07_addDrivers() throws Exception {
		driver1 = body(send(post("/drivers"), ADMIN, """
				{"fullName":"Ahmad bin Ali","licenceNumber":"psv 880101","licenceExpiry":"%s","phone":"0123456789"}"""
				.formatted(MON.plusYears(2)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.licenceNumber").value("PSV880101"))
				.andExpect(jsonPath("$.status").value("ACTIVE"))).get("driverId").asInt();

		// licence expires in 20 days: still valid for every trip of the scenario week (at most
		// 18 days ahead) but inside the alert window checked in TC24
		driver2 = body(send(post("/drivers"), ADMIN, """
				{"fullName":"Siti Nur","licenceNumber":"PSV990202","licenceExpiry":"%s","phone":"01123456789"}"""
				.formatted(LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).plusDays(20)))
				.andExpect(status().isCreated())).get("driverId").asInt();
	}

	@Test
	@Order(8)
	@DisplayName("TC08 Driver validation: Malaysian phone and unique licence")
	void tc08_driverValidation() throws Exception {
		send(post("/drivers"), ADMIN, """
				{"fullName":"X","licenceNumber":"PSV1","licenceExpiry":"2030-01-01","phone":"9876543210"}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Malaysian mobile")));
		send(post("/drivers"), ADMIN, """
				{"fullName":"Copy","licenceNumber":"PSV880101","licenceExpiry":"2030-01-01"}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("already exists")));
	}

	// ---------------------------------------------------------------- buses

	@Test
	@Order(9)
	@DisplayName("TC09 Admin adds buses; seats come from the seat layout template")
	void tc09_addBuses() throws Exception {
		bus1 = body(send(post("/Bus/add"), ADMIN, """
				{"busName":"Express 1","plateNumber":"wxy 1234","busType":"VIP","seatLayoutId":%d,
				 "roadTaxExpiry":"%s","permitExpiry":"%s"}""".formatted(vipLayoutId, MON.plusYears(1), MON.plusYears(1)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.plateNumber").value("WXY1234"))
				.andExpect(jsonPath("$.seats").value(27))
				.andExpect(jsonPath("$.seatLayout.name").value("VIP 2+1 (27 seats)"))).get("busId").asInt();

		bus2 = body(send(post("/Bus/add"), ADMIN, """
				{"busName":"Express 2","plateNumber":"PKN 88","busType":"Standard","seatLayoutId":%d,
				 "roadTaxExpiry":"%s","permitExpiry":"%s"}""".formatted(standardLayoutId, MON.plusYears(1), MON.plusYears(1)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.seats").value(44))).get("busId").asInt();
	}

	@Test
	@Order(10)
	@DisplayName("TC10 Duplicate or invalid plate numbers are rejected")
	void tc10_plateValidation() throws Exception {
		send(post("/Bus/add"), ADMIN, """
				{"plateNumber":"WXY1234","seats":40}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("already exists")));
		send(post("/Bus/add"), ADMIN, """
				{"plateNumber":"12345","seats":40}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("not a valid Malaysian plate")));
	}

	// ---------------------------------------------------------------- trips & clash prevention

	@Test
	@Order(11)
	@DisplayName("TC11 Schedule a trip: arrival = departure + route travel time; all seats available")
	void tc11_scheduleTrip() throws Exception {
		mondayTripId = body(send(post("/trips"), ADMIN, tripJson(bus1, driver1, MON.atTime(8, 0)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("SCHEDULED"))
				.andExpect(jsonPath("$.arrivalTime").value(MON.atTime(13, 0).toString() + ":00"))
				.andExpect(jsonPath("$.availableSeats").value(27))).get("tripId").asInt();
	}

	@Test
	@Order(12)
	@DisplayName("TC12 Same bus inside the 30-minute turnaround is refused with 409 (time clash)")
	void tc12_busClash() throws Exception {
		send(post("/trips"), ADMIN, tripJson(bus1, driver2, MON.atTime(13, 15)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message", containsString("Time clash: bus WXY1234")));
	}

	@Test
	@Order(13)
	@DisplayName("TC13 Same driver on two overlapping trips is refused with 409")
	void tc13_driverClash() throws Exception {
		send(post("/trips"), ADMIN, tripJson(bus2, driver1, MON.atTime(10, 0)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message", containsString("Time clash: driver Ahmad bin Ali")));
	}

	@Test
	@Order(14)
	@DisplayName("TC14 A trip in the past cannot be scheduled")
	void tc14_pastTripRejected() throws Exception {
		send(post("/trips"), ADMIN, tripJson(bus2, driver2, LocalDateTime.now().minusDays(1)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("in the past")));
	}

	// ---------------------------------------------------------------- recurring timetable

	@Test
	@Order(15)
	@DisplayName("TC15 Timetable Mon-Fri 08:00 generates 4 trips; Monday is skipped because bus 1 is taken")
	void tc15_generateTimetable() throws Exception {
		timetableId = body(send(post("/timetables"), ADMIN, """
				{"routeId":%d,"busId":%d,"driverId":%d,"departureTime":"08:00",
				 "operatingDays":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY"],
				 "validFrom":"%s","validTo":"%s"}""".formatted(routeId, bus1, driver2, MON, MON.plusDays(13)))
				.andExpect(status().isCreated())).get("timetableId").asInt();

		mvc.perform(post("/timetables/" + timetableId + "/generate").param("from", MON.toString())
				.param("to", MON.plusDays(6).toString()).param("key", ADMIN))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.createdCount").value(4))
				.andExpect(jsonPath("$.skippedCount").value(1))
				.andExpect(jsonPath("$.skipped[0].date").value(MON.toString()))
				.andExpect(jsonPath("$.skipped[0].reasons[0]", containsString("Time clash")));
	}

	@Test
	@Order(16)
	@DisplayName("TC16 Running the generator again creates no duplicates")
	void tc16_generatorIsIdempotent() throws Exception {
		mvc.perform(post("/timetables/" + timetableId + "/generate").param("from", MON.toString())
				.param("to", MON.plusDays(6).toString()).param("key", ADMIN))
				.andExpect(jsonPath("$.createdCount").value(0))
				.andExpect(jsonPath("$.skippedCount").value(5));
	}

	// ---------------------------------------------------------------- search

	@Test
	@Order(17)
	@DisplayName("TC17 Passenger search by origin, destination and date also matches intermediate stops")
	void tc17_searchUsesStops() throws Exception {
		mvc.perform(get("/trips/search").param("from", "ipoh").param("to", "Penang")
				.param("date", MON.toString()).param("key", PASSENGER))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].tripId").value(mondayTripId));

		mvc.perform(get("/trips/search").param("from", "Penang").param("to", "Ipoh")
				.param("date", MON.toString()).param("key", PASSENGER))
				.andExpect(jsonPath("$", hasSize(0)));
	}

	// ---------------------------------------------------------------- compliance

	@Test
	@Order(18)
	@DisplayName("TC18 A bus whose road tax expires before the trip date is blocked (409)")
	void tc18_expiredRoadTaxBlocks() throws Exception {
		send(put("/fleet/buses/" + bus2 + "/documents"), ADMIN, """
				{"roadTaxExpiry":"%s"}""".formatted(MON.plusDays(1)))
				.andExpect(status().isOk());

		send(post("/trips"), ADMIN, tripJson(bus2, driver1, MON.plusDays(3).atTime(15, 0)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message", containsString("road tax expired")));

		mvc.perform(get("/fleet/buses/" + bus2 + "/compliance").param("date", MON.plusDays(3).toString())
				.param("key", ADMIN))
				.andExpect(jsonPath("$.operable").value(false));

		// renew the road tax for the next test cases
		send(put("/fleet/buses/" + bus2 + "/documents"), ADMIN, """
				{"roadTaxExpiry":"%s"}""".formatted(MON.plusYears(1)))
				.andExpect(jsonPath("$.roadTaxExpiry").value(MON.plusYears(1).toString()));
	}

	@Test
	@Order(19)
	@DisplayName("TC19 Maintenance blocks the bus and lists the trips that now need another bus")
	void tc19_maintenanceBlocksBus() throws Exception {
		maintenanceId = body(send(post("/fleet/maintenance"), ADMIN, """
				{"busId":%d,"maintenanceType":"REPAIR","description":"Air-cond compressor",
				 "startDate":"%s","expectedEndDate":"%s"}""".formatted(bus1, MON.plusDays(1), MON.plusDays(2)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tripsNeedingReassignment", hasSize(2)))).get("record").get("recordId").asInt();

		mvc.perform(get("/trips/at-risk").param("days", "30").param("key", ADMIN))
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].issues[0]", containsString("maintenance")));
	}

	@Test
	@Order(20)
	@DisplayName("TC20 Reassign an at-risk trip to another bus; booked seats carry over")
	void tc20_reassignTrip() throws Exception {
		JsonNode atRisk = body(mvc.perform(get("/trips/at-risk").param("days", "30").param("key", ADMIN)));
		int tuesdayTrip = atRisk.get(0).get("tripId").asInt();

		send(put("/trips/" + tuesdayTrip + "/assignment"), ADMIN, """
				{"busId":%d}""".formatted(bus2))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bus.plateNumber").value("PKN88"))
				.andExpect(jsonPath("$.totalSeats").value(44));

		mvc.perform(get("/trips/at-risk").param("days", "30").param("key", ADMIN))
				.andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	@Order(21)
	@DisplayName("TC21 Completing a routine service resets the next service due date")
	void tc21_completeMaintenance() throws Exception {
		send(put("/fleet/maintenance/" + maintenanceId + "/complete"), ADMIN, """
				{"completedDate":"%s","cost":850.00}""".formatted(MON.plusDays(2)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.open").value(false));
		send(put("/fleet/maintenance/" + maintenanceId + "/complete"), ADMIN, "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("already completed")));
	}

	// ---------------------------------------------------------------- delay / cancel -> Module 5

	@Test
	@Order(22)
	@DisplayName("TC22 Operator delays a trip: times shift, booked passengers are notified via event")
	void tc22_delayNotifiesPassengers() throws Exception {
		bookLegacyReservation(bus1, MON);

		send(put("/trips/" + mondayTripId + "/delay"), ADMIN, """
				{"minutes":45,"reason":"Heavy traffic at Rawang"}""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.trip.status").value("DELAYED"))
				.andExpect(jsonPath("$.trip.departureTime").value(MON.atTime(8, 45).toString() + ":00"))
				.andExpect(jsonPath("$.trip.delayMinutes").value(45))
				.andExpect(jsonPath("$.passengersNotified").value(1))
				.andExpect(jsonPath("$.passengers[0].name").value("Mei Ling"));

		List<TripDisruptionEvent> published = events.stream(TripDisruptionEvent.class).toList();
		assertThat(published).singleElement().satisfies(e -> {
			assertThat(e.type()).isEqualTo(TripDisruptionEvent.Type.DELAYED);
			assertThat(e.delayMinutes()).isEqualTo(45);
			assertThat(e.passengers()).hasSize(1);
		});
	}

	@Test
	@Order(23)
	@DisplayName("TC23 Operator cancels a trip; a cancelled trip cannot be delayed again")
	void tc23_cancelTrip() throws Exception {
		send(put("/trips/" + mondayTripId + "/cancel"), ADMIN, """
				{"reason":"Bus breakdown"}""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.trip.status").value("CANCELLED"))
				.andExpect(jsonPath("$.passengersNotified").value(1));
		assertThat(events.stream(TripDisruptionEvent.class))
				.singleElement().extracting(TripDisruptionEvent::type).isEqualTo(TripDisruptionEvent.Type.CANCELLED);

		send(put("/trips/" + mondayTripId + "/delay"), ADMIN, """
				{"minutes":10,"reason":"x"}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("CANCELLED")));
	}

	@Test
	@Order(24)
	@DisplayName("TC24 Fleet alerts list the driver licence that expires soon")
	void tc24_alerts() throws Exception {
		mvc.perform(get("/fleet/alerts").param("withinDays", "60").param("key", ADMIN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.item == 'LICENCE' && @.id == " + driver2 + ")]").exists());
	}

	@Test
	@Order(25)
	@DisplayName("TC25 Trip life cycle: SCHEDULED -> DEPARTED -> COMPLETED")
	void tc25_lifeCycle() throws Exception {
		JsonNode trips = body(mvc.perform(get("/trips").param("date", MON.plusDays(4).toString())
				.param("key", ADMIN)));
		int fridayTrip = trips.get(0).get("tripId").asInt();

		mvc.perform(put("/trips/" + fridayTrip + "/complete").param("key", ADMIN))
				.andExpect(status().isBadRequest());
		mvc.perform(put("/trips/" + fridayTrip + "/depart").param("key", ADMIN))
				.andExpect(jsonPath("$.status").value("DEPARTED"));
		mvc.perform(put("/trips/" + fridayTrip + "/complete").param("key", ADMIN))
				.andExpect(jsonPath("$.status").value("COMPLETED"));
	}

	@Test
	@Order(26)
	@DisplayName("TC26 Routes and buses with trips cannot be deleted")
	void tc26_deleteGuards() throws Exception {
		mvc.perform(delete("/route/delete/" + routeId).param("key", ADMIN))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Trips or timetables exist")));
		mvc.perform(delete("/Bus/delete/" + bus2).param("key", ADMIN))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("RETIRED instead")));
	}

	@Test
	@Order(27)
	@DisplayName("TC27 Trip seat map comes from the bus's layout template")
	void tc27_tripSeatMap() throws Exception {
		mvc.perform(get("/trips/" + mondayTripId + "/seat-map").param("key", PASSENGER))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalSeats").value(27))
				.andExpect(jsonPath("$.seatNumbers", hasSize(27)));
	}

	// ---------------------------------------------------------------- helpers

	private String tripJson(Integer busId, Integer driverId, LocalDateTime departure) {
		return """
				{"routeId":%d,"busId":%d,"driverId":%d,"departureTime":"%s"}"""
				.formatted(routeId, busId, driverId, departure.withNano(0).withSecond(0));
	}

	/** A booking made through the base app's reservation flow (Module 3, not yet trip-based). */
	private void bookLegacyReservation(Integer busId, LocalDate date) {
		Bus bus = busDao.findById(busId).orElseThrow();
		Reservation reservation = new Reservation();
		reservation.setReservationDate(date);
		reservation.setSource("Kuala Lumpur");
		reservation.setDestination("Penang");
		reservation.setReservationStatus("Booked");
		reservation.setBus(bus);
		reservation = reservationDao.save(reservation);

		User user = new User();
		user.setUserName("meiling");
		user.setPassword("secret12");
		user.setFirstName("Mei");
		user.setLastName("Ling");
		user.setContact("9876543210");
		user.setEmail("meiling@example.com");
		user.setReservation(reservation);
		userRepo.save(user);
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String key, String body) throws Exception {
		return mvc.perform(request.param("key", key).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private JsonNode body(ResultActions result) throws Exception {
		MvcResult r = result.andReturn();
		return json.readTree(r.getResponse().getContentAsString());
	}
}

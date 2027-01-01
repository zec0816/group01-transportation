package com.masai.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.masai.model.Bus;
import com.masai.model.Driver;
import com.masai.model.Reservation;
import com.masai.model.Route;
import com.masai.model.SeatLayout;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.model.User;
import com.masai.repository.BusDao;
import com.masai.repository.DriverRepo;
import com.masai.repository.ReservationDao;
import com.masai.repository.RouteRepo;
import com.masai.repository.SeatLayoutRepo;
import com.masai.repository.TripRepo;
import com.masai.repository.UserRepo;

/**
 * Module 5 - sample data for a live demo while booking (Module 3) is not finished. Off by default;
 * start with BOOKMYBUS_FEEDBACK_DEMO_DATA=true to add it once to the local database.
 *
 * Passengers siti / siti1234 and raju / raju1234 are each booked on a trip that leaves tomorrow.
 */
@Component
@ConditionalOnProperty(name = "bookmybus.feedback.demo-data", havingValue = "true")
public class Module5DemoData {

	private static final Logger log = LoggerFactory.getLogger(Module5DemoData.class);

	private final UserRepo userRepo;
	private final RouteRepo routeRepo;
	private final BusDao busDao;
	private final DriverRepo driverRepo;
	private final TripRepo tripRepo;
	private final ReservationDao reservationDao;
	private final SeatLayoutRepo seatLayoutRepo;
	private final Clock clock;

	public Module5DemoData(UserRepo userRepo, RouteRepo routeRepo, BusDao busDao, DriverRepo driverRepo,
			TripRepo tripRepo, ReservationDao reservationDao, SeatLayoutRepo seatLayoutRepo, Clock clock) {
		this.userRepo = userRepo;
		this.routeRepo = routeRepo;
		this.busDao = busDao;
		this.driverRepo = driverRepo;
		this.tripRepo = tripRepo;
		this.reservationDao = reservationDao;
		this.seatLayoutRepo = seatLayoutRepo;
		this.clock = clock;
	}

	/** Runs once the application is ready, so the seat layout templates have been seeded. */
	@EventListener(ApplicationReadyEvent.class)
	@Transactional
	public void addDemoData() {
		if (userRepo.findByUserName("siti") != null) {
			log.info("Module 5 demo data is already there");
			return;
		}
		// the base app's admin session uses user id 1, so the demo passengers must not get that id
		user("demo.first", "First", "User", null);

		LocalDate today = LocalDate.now(clock);
		SeatLayout layout = seatLayoutRepo.findByNameIgnoreCase(SeatLayoutSeeder.STANDARD_TEMPLATE).orElseThrow();
		Route penang = routeRepo.save(new Route(null, "Shah Alam", "Penang", 365, null));
		penang.setDurationMinutes(300);
		Route melaka = routeRepo.save(new Route(null, "Shah Alam", "Melaka", 140, null));
		melaka.setDurationMinutes(120);
		Bus bus1 = bus("VDM5001", "Demo Express 1", layout, today);
		Bus bus2 = bus("VDM5002", "Demo Express 2", layout, today);
		Driver farid = driver("Farid Hassan", "DEMO0001", today);
		Driver lim = driver("Lim Wei Jie", "DEMO0002", today);

		// past trips, for the dashboard and the driver scores
		trip(penang, bus1, farid, today.minusDays(3).atTime(9, 0), TripStatus.COMPLETED, 0, 38);
		trip(penang, bus1, farid, today.minusDays(5).atTime(9, 0), TripStatus.COMPLETED, 10, 31);
		trip(melaka, bus2, lim, today.minusDays(4).atTime(14, 0), TripStatus.COMPLETED, 40, 22);
		trip(melaka, bus2, lim, today.minusDays(2).atTime(14, 0), TripStatus.COMPLETED, 0, 27);
		trip(melaka, bus2, lim, today.minusDays(1).atTime(14, 0), TripStatus.CANCELLED, 0, 5);

		// tomorrow's trips, one booked passenger each (the base app allows one reservation per bus)
		LocalDate tomorrow = today.plusDays(1);
		trip(penang, bus1, farid, tomorrow.atTime(9, 0), TripStatus.SCHEDULED, 0, 1);
		trip(melaka, bus2, lim, tomorrow.atTime(14, 0), TripStatus.SCHEDULED, 0, 1);
		user("siti", "Siti", "Aminah", booking(bus1, penang, tomorrow));
		user("raju", "Raju", "Kumar", booking(bus2, melaka, tomorrow));
		log.info("Module 5 demo data added. Passengers: siti / siti1234 and raju / raju1234");
	}

	private void user(String name, String first, String last, Reservation reservation) {
		User user = new User();
		user.setUserName(name);
		user.setPassword(name.contains(".") ? "unused12" : name + "1234");
		user.setFirstName(first);
		user.setLastName(last);
		user.setContact("9876543210");
		user.setEmail(name + "@example.com");
		user.setReservation(reservation);
		userRepo.save(user);
	}

	private Reservation booking(Bus bus, Route route, LocalDate date) {
		Reservation reservation = new Reservation(null, date, route.getRouteFrom(), route.getRouteTo());
		reservation.setReservationStatus("Booked");
		reservation.setReservationType("Online");
		reservation.setBus(bus);
		return reservationDao.save(reservation);
	}

	private Bus bus(String plate, String name, SeatLayout layout, LocalDate today) {
		Bus bus = new Bus();
		bus.setPlateNumber(plate);
		bus.setBusName(name);
		bus.setBusType("AC");
		bus.setSeatLayout(layout);
		bus.setSeats(layout.getTotalSeats());
		bus.setRoadTaxExpiry(today.plusYears(1));
		bus.setPermitExpiry(today.plusYears(1));
		bus.setNextServiceDue(today.plusDays(80));
		return busDao.save(bus);
	}

	private Driver driver(String name, String licence, LocalDate today) {
		Driver driver = new Driver();
		driver.setFullName(name);
		driver.setLicenceNumber(licence);
		driver.setLicenceExpiry(today.plusYears(2));
		driver.setPhone("0123456789");
		return driverRepo.save(driver);
	}

	private void trip(Route route, Bus bus, Driver driver, LocalDateTime departure, TripStatus status, int delay,
			int seatsSold) {
		Trip trip = Trip.schedule(route, bus, driver, departure, departure.plusMinutes(route.getDurationMinutes()), null);
		trip.setDepartureTime(departure.plusMinutes(delay));
		trip.setArrivalTime(trip.getArrivalTime().plusMinutes(delay));
		trip.setDelayMinutes(delay);
		trip.setStatus(status);
		trip.setAvailableSeats(trip.getTotalSeats() - seatsSold);
		tripRepo.save(trip);
	}
}

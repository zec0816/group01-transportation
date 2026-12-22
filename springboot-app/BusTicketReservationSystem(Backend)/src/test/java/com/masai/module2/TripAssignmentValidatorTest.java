package com.masai.module2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.masai.config.SchedulingProperties;
import com.masai.exception.ScheduleConflictException;
import com.masai.model.Bus;
import com.masai.model.Driver;
import com.masai.model.Route;
import com.masai.model.Trip;
import com.masai.repository.TripRepo;
import com.masai.service.FleetComplianceService;
import com.masai.service.TripAssignmentValidator;

/** Module 2 unit tests - bus/driver assignment with time-clash prevention. */
class TripAssignmentValidatorTest {

	private static final LocalDateTime DEP = LocalDateTime.of(2027, 1, 4, 8, 0);
	private static final LocalDateTime ARR = DEP.plusHours(5);

	private final TripRepo tripRepo = mock(TripRepo.class);
	private final FleetComplianceService compliance = mock(FleetComplianceService.class);
	private final SchedulingProperties properties = new SchedulingProperties();
	private TripAssignmentValidator validator;
	private Bus bus;
	private Driver driver;

	@BeforeEach
	void setUp() {
		properties.setTurnaroundBufferMinutes(30);
		validator = new TripAssignmentValidator(tripRepo, compliance, properties);
		bus = new Bus();
		bus.setBusId(1);
		bus.setPlateNumber("WXY1234");
		driver = new Driver();
		driver.setDriverId(2);
		driver.setFullName("Ali");
		when(compliance.busIssues(any(), any())).thenReturn(List.of());
		when(compliance.driverIssues(any(), any())).thenReturn(List.of());
		when(tripRepo.findBusClashes(any(), any(), any(), any())).thenReturn(List.of());
		when(tripRepo.findDriverClashes(any(), any(), any(), any())).thenReturn(List.of());
	}

	@Test
	@DisplayName("Clash search window is widened by the turnaround buffer on both sides")
	void searchWindowIncludesBuffer() {
		assertThat(validator.problems(bus, driver, DEP, ARR, null)).isEmpty();

		verify(tripRepo).findBusClashes(1, DEP.minusMinutes(30), ARR.plusMinutes(30), -1);
		verify(tripRepo).findDriverClashes(2, DEP.minusMinutes(30), ARR.plusMinutes(30), -1);
	}

	@Test
	@DisplayName("A trip being reassigned is excluded from its own clash check")
	void reassignmentExcludesItself() {
		validator.problems(bus, driver, DEP, ARR, 42);
		verify(tripRepo).findBusClashes(eq(1), any(), any(), eq(42));
	}

	@Test
	@DisplayName("Overlapping trip of the same bus is rejected with a readable reason")
	void busClashIsRejected() {
		Trip other = new Trip();
		other.setTripId(9);
		other.setRoute(new Route(1, "Kuala Lumpur", "Penang", 355, null));
		other.setDepartureTime(DEP.plusHours(1));
		other.setArrivalTime(ARR.plusHours(1));
		when(tripRepo.findBusClashes(any(), any(), any(), any())).thenReturn(List.of(other));

		assertThatThrownBy(() -> validator.check(bus, driver, DEP, ARR, null))
				.isInstanceOf(ScheduleConflictException.class)
				.hasMessageContaining("Time clash: bus WXY1234 is already on trip #9");
	}

	@Test
	@DisplayName("Overnight trip is compliance-checked on both calendar days")
	void overnightTripChecksBothDays() throws Exception {
		LocalDateTime night = LocalDateTime.of(2027, 1, 4, 22, 0);
		when(compliance.busIssues(bus, LocalDate.of(2027, 1, 5))).thenReturn(List.of("road tax expired"));

		assertThat(validator.problems(bus, driver, night, night.plusHours(6), null))
				.containsExactly("road tax expired");
	}
}

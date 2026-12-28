package com.bookmybus.api.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Rules that live on the shared POJOs. */
class ModelRulesTest {

	@Test
	void routeServesJourneysBetweenItsStopsInTravelOrder() {
		Route route = new Route(1L, "Kuala Lumpur", "Penang", 355, 300);
		route.setStops(List.of(new RouteStop(2L, 1L, "Ipoh", 2, 205, 160), new RouteStop(1L, 1L, "Tapah", 1, 150, 110)));
		assertEquals(List.of("Kuala Lumpur", "Tapah", "Ipoh", "Penang"), route.stopSequence());
		assertTrue(route.serves("tapah", " PENANG "));
		assertTrue(route.serves("Kuala Lumpur", "Ipoh"));
		assertFalse(route.serves("Ipoh", "Tapah"));
		assertFalse(route.serves("Ipoh", "Johor Bahru"));
	}

	@Test
	void maintenanceBlocksFromStartUntilTheLastWorkshopDay() {
		MaintenanceRecord r = new MaintenanceRecord();
		r.setStartDate(LocalDate.of(2027, 1, 10));
		assertTrue(r.blocks(LocalDate.of(2027, 3, 1)), "open with no end date blocks every later day");
		r.setExpectedEndDate(LocalDate.of(2027, 1, 12));
		assertFalse(r.blocks(LocalDate.of(2027, 1, 9)));
		assertTrue(r.blocks(LocalDate.of(2027, 1, 12)));
		assertFalse(r.blocks(LocalDate.of(2027, 1, 13)));
		r.setCompletedDate(LocalDate.of(2027, 1, 10));
		assertTrue(r.blocks(LocalDate.of(2027, 1, 10)), "the completion day still counts as a workshop day");
		assertFalse(r.blocks(LocalDate.of(2027, 1, 11)));
	}

	@Test
	void timetableRunsOnlyOnItsDaysInsideItsValidity() {
		Timetable t = new Timetable();
		t.setDepartureTime(LocalTime.of(8, 0));
		t.setOperatingDays(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
		t.setValidFrom(LocalDate.of(2027, 1, 4));
		t.setValidTo(LocalDate.of(2027, 1, 15));
		assertTrue(t.runsOn(LocalDate.of(2027, 1, 4)));
		assertFalse(t.runsOn(LocalDate.of(2027, 1, 5)));
		assertFalse(t.runsOn(LocalDate.of(2027, 1, 18)));
		t.setActive(false);
		assertFalse(t.runsOn(LocalDate.of(2027, 1, 8)));
	}

	@Test
	void seatLayoutTotals() {
		assertEquals(27, new SeatLayout(1L, "VIP", LayoutType.VIP_2_1, 9, 0).getTotalSeats());
		assertEquals(44, new SeatLayout(2L, "Std", LayoutType.STANDARD_2_2, 10, 4).getTotalSeats());
	}
}

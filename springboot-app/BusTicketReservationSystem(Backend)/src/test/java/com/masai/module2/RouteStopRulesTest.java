package com.masai.module2;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.masai.model.Route;
import com.masai.model.RouteStop;

/** Module 2 unit tests - intermediate stops decide which journeys a route can serve. */
class RouteStopRulesTest {

	private Route klToPenang() {
		Route route = new Route(1, "Kuala Lumpur", "Penang", 355, null);
		route.setDurationMinutes(300);
		RouteStop ipoh = new RouteStop("Ipoh", 2, 205, 160);
		RouteStop tapah = new RouteStop("Tapah", 1, 150, 110);
		route.setStops(new java.util.ArrayList<>(List.of(ipoh, tapah))); // deliberately out of order
		return route;
	}

	@Test
	@DisplayName("Stop sequence is origin, stops by stopOrder, destination")
	void stopSequenceIsOrdered() {
		assertThat(klToPenang().stopSequence()).containsExactly("Kuala Lumpur", "Tapah", "Ipoh", "Penang");
	}

	@Test
	@DisplayName("Route serves origin->destination, origin->stop, stop->stop and stop->destination (case-insensitive)")
	void servesForwardJourneys() {
		Route route = klToPenang();
		assertThat(route.serves("Kuala Lumpur", "Penang")).isTrue();
		assertThat(route.serves("kuala lumpur", "ipoh")).isTrue();
		assertThat(route.serves("Tapah", "Ipoh")).isTrue();
		assertThat(route.serves("Ipoh", "Penang")).isTrue();
	}

	@Test
	@DisplayName("Route does not serve backward journeys or unknown places")
	void doesNotServeBackwardOrUnknown() {
		Route route = klToPenang();
		assertThat(route.serves("Penang", "Ipoh")).isFalse();
		assertThat(route.serves("Ipoh", "Tapah")).isFalse();
		assertThat(route.serves("Kuala Lumpur", "Johor Bahru")).isFalse();
		assertThat(route.serves("Ipoh", "Ipoh")).isFalse();
	}
}

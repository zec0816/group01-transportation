package com.bookmybus.fleet.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.RouteStop;

/** Validation of routes and their intermediate stops. */
public final class RouteRules {

	private RouteRules() {
	}

	public static void validateEndpoints(Route route) throws FleetException {
		if (isBlank(route.getRouteFrom()) || isBlank(route.getRouteTo())) {
			throw new FleetException("routeFrom and routeTo are mandatory");
		}
		route.setRouteFrom(route.getRouteFrom().trim());
		route.setRouteTo(route.getRouteTo().trim());
		if (route.getRouteFrom().equalsIgnoreCase(route.getRouteTo())) {
			throw new FleetException("routeFrom and routeTo cannot be the same place");
		}
	}

	public static void validateNumbers(Route route) throws FleetException {
		if (route.getDistanceKm() != null && route.getDistanceKm() <= 0) {
			throw new FleetException("distance must be greater than 0 km");
		}
		if (route.getDurationMinutes() != null && route.getDurationMinutes() <= 0) {
			throw new FleetException("durationMinutes must be greater than 0");
		}
	}

	/**
	 * Stops need a name that differs from the origin, the destination and each other;
	 * a unique order; and, where given, distances and times that grow along the route
	 * and stay inside the route's total distance and travel time.
	 */
	public static void validateStops(Route route, List<RouteStop> stops) throws FleetException {
		Set<String> names = new HashSet<>();
		Set<Integer> orders = new HashSet<>();
		for (RouteStop stop : stops) {
			if (isBlank(stop.getStopName())) {
				throw new FleetException("Every stop needs a name");
			}
			String name = stop.getStopName().trim().toLowerCase();
			if (name.equalsIgnoreCase(route.getRouteFrom()) || name.equalsIgnoreCase(route.getRouteTo())) {
				throw new FleetException("Stop '" + stop.getStopName() + "' is the route's origin or destination");
			}
			if (!names.add(name)) {
				throw new FleetException("Stop '" + stop.getStopName() + "' is listed twice");
			}
			if (stop.getStopOrder() < 1 || !orders.add(stop.getStopOrder())) {
				throw new FleetException("Stop orders must be unique positive numbers (problem at '"
						+ stop.getStopName() + "')");
			}
		}
		List<RouteStop> ordered = new ArrayList<>(stops);
		ordered.sort(Comparator.comparingInt(RouteStop::getStopOrder));
		int lastKm = 0;
		int lastMinutes = 0;
		for (RouteStop stop : ordered) {
			Integer km = stop.getKmFromOrigin();
			if (km != null) {
				if (km <= lastKm || (route.getDistanceKm() != null && km >= route.getDistanceKm())) {
					throw new FleetException("Stop '" + stop.getStopName() + "' km from origin (" + km
							+ ") must be more than the previous stop and less than the route distance");
				}
				lastKm = km;
			}
			Integer minutes = stop.getMinutesFromOrigin();
			if (minutes != null) {
				if (minutes <= lastMinutes
						|| (route.getDurationMinutes() != null && minutes >= route.getDurationMinutes())) {
					throw new FleetException("Stop '" + stop.getStopName() + "' minutes from origin (" + minutes
							+ ") must be more than the previous stop and less than the route travel time");
				}
				lastMinutes = minutes;
			}
		}
	}

	static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}

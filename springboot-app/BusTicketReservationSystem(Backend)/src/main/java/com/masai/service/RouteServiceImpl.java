package com.masai.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.exception.RouteException;
import com.masai.exception.UserException;
import com.masai.model.Route;
import com.masai.model.RouteStop;
import com.masai.repository.RouteRepo;
import com.masai.repository.TimetableRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional
public class RouteServiceImpl implements RouteService {

	private final RouteRepo rRepo;
	private final TripRepo tripRepo;
	private final TimetableRepo timetableRepo;
	private final AccessGuard accessGuard;

	public RouteServiceImpl(RouteRepo rRepo, TripRepo tripRepo, TimetableRepo timetableRepo, AccessGuard accessGuard) {
		this.rRepo = rRepo;
		this.tripRepo = tripRepo;
		this.timetableRepo = timetableRepo;
		this.accessGuard = accessGuard;
	}

	@Override
	public Route addRoute(Route route, String key) throws RouteException, UserException {
		accessGuard.requireStaff(key, "add Route");

		validateEndpoints(route);
		Route existing = rRepo.findByRouteFromAndRouteTo(route.getRouteFrom(), route.getRouteTo());
		if (existing != null) {
			throw new RouteException("Route from : " + route.getRouteFrom() + " to " + route.getRouteTo() + " already exists");
		}
		validateNumbers(route.getDistance(), route.getDurationMinutes());

		List<RouteStop> stops = route.getStops() == null ? new ArrayList<>() : new ArrayList<>(route.getStops());
		route.setRouteId(null);
		route.setStops(new ArrayList<>());
		route.setBuslist(new ArrayList<>());
		attachStops(route, stops);

		return rRepo.save(route);
	}

	@Override
	public Route updateRoute(Route route, String key) throws RouteException, UserException {
		accessGuard.requireStaff(key, "update Route");
		if (route.getRouteId() == null) {
			throw new RouteException("routeId is mandatory to update a Route");
		}
		Route existingRoute = rRepo.findById(route.getRouteId())
				.orElseThrow(() -> new RouteException("No route exist to update please save the Route first"));

		if (existingRoute.getBuslist() != null && !existingRoute.getBuslist().isEmpty()) {
			throw new RouteException("Cannot update Route ! Already buses are Scheduled for this route");
		}

		boolean endpointsChange = (route.getRouteFrom() != null && !route.getRouteFrom().equals(existingRoute.getRouteFrom()))
				|| (route.getRouteTo() != null && !route.getRouteTo().equals(existingRoute.getRouteTo()));
		if (endpointsChange && isInUse(existingRoute.getRouteId())) {
			throw new RouteException("Cannot change the origin/destination of Route " + existingRoute.getRouteId()
					+ ": trips or timetables already use it. Create a new route instead");
		}

		if (route.getRouteFrom() != null) existingRoute.setRouteFrom(route.getRouteFrom().trim());
		if (route.getRouteTo() != null) existingRoute.setRouteTo(route.getRouteTo().trim());
		if (route.getDistance() != null) existingRoute.setDistance(route.getDistance());
		if (route.getDurationMinutes() != null) existingRoute.setDurationMinutes(route.getDurationMinutes());

		validateEndpoints(existingRoute);
		validateNumbers(existingRoute.getDistance(), existingRoute.getDurationMinutes());
		if (endpointsChange) {
			Route clash = rRepo.findByRouteFromAndRouteTo(existingRoute.getRouteFrom(), existingRoute.getRouteTo());
			if (clash != null && !clash.getRouteId().equals(existingRoute.getRouteId())) {
				throw new RouteException("Route from : " + existingRoute.getRouteFrom() + " to "
						+ existingRoute.getRouteTo() + " already exists");
			}
		}
		// stops must still fit inside the (possibly shorter) route
		validateStops(existingRoute, new ArrayList<>(existingRoute.getStops()));

		return rRepo.save(existingRoute);
	}

	@Override
	public Route deleteRoute(Integer routeId, String key) throws RouteException, UserException {
		accessGuard.requireStaff(key, "delete Route");
		Route rot = find(routeId);

		if (rot.getBuslist() != null && !rot.getBuslist().isEmpty()) {
			throw new RouteException("Cannot delete Route ! Already buses are Scheduled for this route");
		}
		if (tripRepo.existsByRoute_RouteId(routeId) || timetableRepo.existsByRoute_RouteId(routeId)) {
			throw new RouteException("Cannot delete Route ! Trips or timetables exist for this route");
		}
		rRepo.delete(rot);
		return rot;
	}

	@Override
	@Transactional(readOnly = true)
	public Route viewRoute(Integer routeId, String key) throws RouteException, UserException {
		accessGuard.requireLogin(key, "view Route");
		return find(routeId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Route> viewAllRoute(String key) throws RouteException, UserException {
		accessGuard.requireLogin(key, "view Route");
		List<Route> routeList = rRepo.findAll();
		if (routeList.isEmpty()) {
			throw new RouteException("Route list is empty");
		}
		return routeList;
	}

	// ---------------- Module 2: stops ----------------

	@Override
	@Transactional(readOnly = true)
	public List<RouteStop> viewStops(Integer routeId, String key) throws RouteException, UserException {
		accessGuard.requireLogin(key, "view Route stops");
		return find(routeId).getStops();
	}

	@Override
	public Route replaceStops(Integer routeId, List<RouteStop> stops, String key) throws RouteException, UserException {
		accessGuard.requireStaff(key, "change Route stops");
		Route route = find(routeId);
		List<RouteStop> newStops = stops == null ? new ArrayList<>() : new ArrayList<>(stops);
		route.getStops().clear();
		attachStops(route, newStops);
		return rRepo.save(route);
	}

	// ---------------- validation ----------------

	private void attachStops(Route route, List<RouteStop> stops) throws RouteException {
		// stops without an explicit order keep the order they were sent in
		for (int i = 0; i < stops.size(); i++) {
			if (stops.get(i).getStopOrder() == null) {
				stops.get(i).setStopOrder(i + 1);
			}
		}
		validateStops(route, stops);
		stops.sort(Comparator.comparing(RouteStop::getStopOrder));
		for (RouteStop stop : stops) {
			stop.setStopId(null);
			stop.setStopName(stop.getStopName().trim());
			stop.setRoute(route);
			route.getStops().add(stop);
		}
	}

	/**
	 * Stops must have a name that differs from the origin, the destination and each
	 * other; a unique order; and, where given, distances and times that grow along
	 * the route and stay inside the route's total distance and travel time.
	 */
	static void validateStops(Route route, List<RouteStop> stops) throws RouteException {
		Set<String> names = new HashSet<>();
		Set<Integer> orders = new HashSet<>();
		for (RouteStop stop : stops) {
			if (stop.getStopName() == null || stop.getStopName().isBlank()) {
				throw new RouteException("Every stop needs a stopName");
			}
			String name = stop.getStopName().trim().toLowerCase();
			if (name.equalsIgnoreCase(route.getRouteFrom()) || name.equalsIgnoreCase(route.getRouteTo())) {
				throw new RouteException("Stop '" + stop.getStopName() + "' is the route's origin or destination");
			}
			if (!names.add(name)) {
				throw new RouteException("Stop '" + stop.getStopName() + "' is listed twice");
			}
			if (stop.getStopOrder() == null || stop.getStopOrder() < 1 || !orders.add(stop.getStopOrder())) {
				throw new RouteException("Stop orders must be unique positive numbers (problem at '"
						+ stop.getStopName() + "')");
			}
		}

		List<RouteStop> ordered = new ArrayList<>(stops);
		ordered.sort(Comparator.comparing(RouteStop::getStopOrder));
		Integer lastKm = 0;
		Integer lastMinutes = 0;
		for (RouteStop stop : ordered) {
			Integer km = stop.getKmFromOrigin();
			if (km != null) {
				if (km <= lastKm || (route.getDistance() != null && km >= route.getDistance())) {
					throw new RouteException("Stop '" + stop.getStopName() + "' kmFromOrigin " + km
							+ " must be greater than the previous stop and less than the route distance");
				}
				lastKm = km;
			}
			Integer minutes = stop.getMinutesFromOrigin();
			if (minutes != null) {
				if (minutes <= lastMinutes
						|| (route.getDurationMinutes() != null && minutes >= route.getDurationMinutes())) {
					throw new RouteException("Stop '" + stop.getStopName() + "' minutesFromOrigin " + minutes
							+ " must be greater than the previous stop and less than the route travel time");
				}
				lastMinutes = minutes;
			}
		}
	}

	private static void validateEndpoints(Route route) throws RouteException {
		if (route.getRouteFrom() == null || route.getRouteFrom().isBlank() || route.getRouteTo() == null
				|| route.getRouteTo().isBlank()) {
			throw new RouteException("routeFrom and routeTo are mandatory");
		}
		route.setRouteFrom(route.getRouteFrom().trim());
		route.setRouteTo(route.getRouteTo().trim());
		if (route.getRouteFrom().equalsIgnoreCase(route.getRouteTo())) {
			throw new RouteException("routeFrom and routeTo cannot be the same place");
		}
	}

	private static void validateNumbers(Integer distance, Integer durationMinutes) throws RouteException {
		if (distance != null && distance <= 0) {
			throw new RouteException("distance must be greater than 0 km");
		}
		if (durationMinutes != null && durationMinutes <= 0) {
			throw new RouteException("durationMinutes must be greater than 0");
		}
	}

	private boolean isInUse(Integer routeId) {
		return tripRepo.existsByRoute_RouteId(routeId) || timetableRepo.existsByRoute_RouteId(routeId);
	}

	private Route find(Integer routeId) throws RouteException {
		return rRepo.findById(routeId).orElseThrow(() -> new RouteException("No route found on this " + routeId + " id"));
	}
}

package com.bookmybus.api.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A route between two terminals, with optional intermediate stops in travel order.
 * The estimated travel time is used to work out a trip's arrival time.
 */
public class Route implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long routeId;
	private String routeFrom;
	private String routeTo;
	/** Total distance in km. */
	private Integer distanceKm;
	/** Estimated travel time from origin to destination, in minutes. */
	private Integer durationMinutes;
	private List<RouteStop> stops = new ArrayList<>();

	public Route() {
	}

	public Route(Long routeId, String routeFrom, String routeTo, Integer distanceKm, Integer durationMinutes) {
		this.routeId = routeId;
		this.routeFrom = routeFrom;
		this.routeTo = routeTo;
		this.distanceKm = distanceKm;
		this.durationMinutes = durationMinutes;
	}

	/** Every place this route serves, in travel order: origin, stops..., destination. */
	public List<String> stopSequence() {
		List<String> places = new ArrayList<>();
		places.add(routeFrom);
		stops.stream().sorted(Comparator.comparingInt(RouteStop::getStopOrder))
				.forEach(s -> places.add(s.getStopName()));
		places.add(routeTo);
		return places;
	}

	/** True when a passenger can travel from -> to on this route (both served, in that order). */
	public boolean serves(String from, String to) {
		List<String> places = stopSequence();
		int fromIndex = indexOfIgnoreCase(places, from);
		int toIndex = indexOfIgnoreCase(places, to);
		return fromIndex >= 0 && toIndex >= 0 && fromIndex < toIndex;
	}

	private static int indexOfIgnoreCase(List<String> places, String name) {
		if (name == null) {
			return -1;
		}
		for (int i = 0; i < places.size(); i++) {
			if (name.trim().equalsIgnoreCase(places.get(i))) {
				return i;
			}
		}
		return -1;
	}

	public String getName() {
		return routeFrom + " -> " + routeTo;
	}

	public Long getRouteId() {
		return routeId;
	}

	public void setRouteId(Long routeId) {
		this.routeId = routeId;
	}

	public String getRouteFrom() {
		return routeFrom;
	}

	public void setRouteFrom(String routeFrom) {
		this.routeFrom = routeFrom;
	}

	public String getRouteTo() {
		return routeTo;
	}

	public void setRouteTo(String routeTo) {
		this.routeTo = routeTo;
	}

	public Integer getDistanceKm() {
		return distanceKm;
	}

	public void setDistanceKm(Integer distanceKm) {
		this.distanceKm = distanceKm;
	}

	public Integer getDurationMinutes() {
		return durationMinutes;
	}

	public void setDurationMinutes(Integer durationMinutes) {
		this.durationMinutes = durationMinutes;
	}

	public List<RouteStop> getStops() {
		return stops;
	}

	public void setStops(List<RouteStop> stops) {
		this.stops = stops == null ? new ArrayList<>() : stops;
	}

	@Override
	public String toString() {
		return "Route #" + routeId + " " + getName();
	}
}

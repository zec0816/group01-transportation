package com.masai.model;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Route between two terminals. Module 2 adds intermediate stops and an
 * estimated travel time (used to work out trip arrival times).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Route {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Integer routeId;

	private String routeFrom;

	private String routeTo;

	/** Total distance in km. */
	private Integer distance;

	/** Module 2: estimated travel time from origin to destination, in minutes. */
	private Integer durationMinutes;

	/** Module 2: intermediate stops, in travel order. */
	@OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("stopOrder ASC")
	private List<RouteStop> stops = new ArrayList<>();

	/** Legacy (base app): buses tied directly to this route. */
	@JsonIgnore
	@OneToMany(cascade = CascadeType.ALL, mappedBy = "route")
	private List<Bus> buslist;

	public Route(Integer routeId, String routeFrom, String routeTo, Integer distance, List<Bus> buslist) {
		this.routeId = routeId;
		this.routeFrom = routeFrom;
		this.routeTo = routeTo;
		this.distance = distance;
		this.buslist = buslist;
	}

	/** Every place this route serves, in travel order: origin, stops..., destination. */
	public List<String> stopSequence() {
		List<String> places = new ArrayList<>();
		places.add(routeFrom);
		if (stops != null) {
			stops.stream().sorted((a, b) -> Integer.compare(a.getStopOrder(), b.getStopOrder()))
					.forEach(s -> places.add(s.getStopName()));
		}
		places.add(routeTo);
		return places;
	}

	/** True when a passenger can travel from -> to on this route (both served, in the right order). */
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

	@Override
	public String toString() {
		return "Route [routeId=" + routeId + ", routeFrom=" + routeFrom + ", routeTo=" + routeTo + ", distance="
				+ distance + "]";
	}
}

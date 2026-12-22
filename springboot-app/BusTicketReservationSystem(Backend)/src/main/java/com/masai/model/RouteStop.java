package com.masai.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Module 2 - an intermediate stop on a route, between Route.routeFrom and Route.routeTo.
 * stopOrder gives the order along the route (1 = first stop after the origin).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class RouteStop {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer stopId;

	private String stopName;

	private Integer stopOrder;

	/** Distance from the route origin in km. */
	private Integer kmFromOrigin;

	/** Travel time from the route origin in minutes (used to show the time the bus reaches the stop). */
	private Integer minutesFromOrigin;

	@JsonIgnore
	@ManyToOne
	private Route route;

	public RouteStop(String stopName, Integer stopOrder, Integer kmFromOrigin, Integer minutesFromOrigin) {
		this.stopName = stopName;
		this.stopOrder = stopOrder;
		this.kmFromOrigin = kmFromOrigin;
		this.minutesFromOrigin = minutesFromOrigin;
	}

	@Override
	public String toString() {
		return "RouteStop [" + stopOrder + ". " + stopName + "]";
	}
}

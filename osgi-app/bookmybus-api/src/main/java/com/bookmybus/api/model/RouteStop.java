package com.bookmybus.api.model;

import java.io.Serializable;

/** An intermediate stop on a route, e.g. Ipoh on Kuala Lumpur -> Penang. */
public class RouteStop implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long stopId;
	private Long routeId;
	private String stopName;
	/** Position along the route, starting at 1. */
	private int stopOrder;
	private Integer kmFromOrigin;
	private Integer minutesFromOrigin;

	public RouteStop() {
	}

	public RouteStop(Long stopId, Long routeId, String stopName, int stopOrder, Integer kmFromOrigin,
			Integer minutesFromOrigin) {
		this.stopId = stopId;
		this.routeId = routeId;
		this.stopName = stopName;
		this.stopOrder = stopOrder;
		this.kmFromOrigin = kmFromOrigin;
		this.minutesFromOrigin = minutesFromOrigin;
	}

	public Long getStopId() {
		return stopId;
	}

	public void setStopId(Long stopId) {
		this.stopId = stopId;
	}

	public Long getRouteId() {
		return routeId;
	}

	public void setRouteId(Long routeId) {
		this.routeId = routeId;
	}

	public String getStopName() {
		return stopName;
	}

	public void setStopName(String stopName) {
		this.stopName = stopName;
	}

	public int getStopOrder() {
		return stopOrder;
	}

	public void setStopOrder(int stopOrder) {
		this.stopOrder = stopOrder;
	}

	public Integer getKmFromOrigin() {
		return kmFromOrigin;
	}

	public void setKmFromOrigin(Integer kmFromOrigin) {
		this.kmFromOrigin = kmFromOrigin;
	}

	public Integer getMinutesFromOrigin() {
		return minutesFromOrigin;
	}

	public void setMinutesFromOrigin(Integer minutesFromOrigin) {
		this.minutesFromOrigin = minutesFromOrigin;
	}
}

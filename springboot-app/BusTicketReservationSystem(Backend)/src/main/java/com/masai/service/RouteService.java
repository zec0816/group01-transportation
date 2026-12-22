package com.masai.service;

import java.util.List;

import com.masai.exception.RouteException;
import com.masai.exception.UserException;
import com.masai.model.Route;
import com.masai.model.RouteStop;

/** Module 2 - PROVIDED interface: routes (existing CRUD) and their intermediate stops (new). */
public interface RouteService {

	public Route addRoute(Route route,String key) throws RouteException, UserException;
	
	public Route updateRoute(Route route,String key) throws RouteException, UserException;
	
	public Route deleteRoute(Integer routeId,String key) throws RouteException, UserException;
	
	public Route viewRoute(Integer routeId,String key) throws RouteException, UserException;
	
	public List<Route> viewAllRoute(String key) throws RouteException, UserException;

	// ---- Module 2: intermediate stops ----

	public List<RouteStop> viewStops(Integer routeId, String key) throws RouteException, UserException;

	/** Replaces all stops of the route with the given list (an empty list removes all stops). */
	public Route replaceStops(Integer routeId, List<RouteStop> stops, String key) throws RouteException, UserException;
	
}

package com.masai.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.masai.exception.RouteException;
import com.masai.exception.UserException;
import com.masai.model.Route;
import com.masai.model.RouteStop;
import com.masai.service.RouteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Module 2 - routes and intermediate stops API. */
@RestController
@CrossOrigin("*")
@RequestMapping("/route")
@Tag(name = "Module 2 - Routes & stops")
public class RouteController {

	private final RouteService rService;

	public RouteController(RouteService rService) {
		this.rService = rService;
	}

	@Operation(summary = "Add a route, optionally with intermediate stops")
	@PostMapping("/add")
	public ResponseEntity<Route> addRouteHandler(@RequestBody Route route, @RequestParam String key)
			throws RouteException, UserException {
		return new ResponseEntity<Route>(rService.addRoute(route, key), HttpStatus.CREATED);
	}

	@PutMapping("/update")
	public ResponseEntity<Route> updateRouteHandler(@RequestBody Route route, @RequestParam String key)
			throws RouteException, UserException {
		return new ResponseEntity<Route>(rService.updateRoute(route, key), HttpStatus.ACCEPTED);
	}

	@DeleteMapping("/delete/{routeId}")
	public ResponseEntity<Route> deleteRouteHandler(@PathVariable("routeId") Integer routeId, @RequestParam String key)
			throws RouteException, UserException {
		return new ResponseEntity<Route>(rService.deleteRoute(routeId, key), HttpStatus.OK);
	}

	@GetMapping("/view/{routeId}")
	public ResponseEntity<Route> viewRouteHandler(@PathVariable("routeId") Integer routeId, @RequestParam String key)
			throws RouteException, UserException {
		return new ResponseEntity<Route>(rService.viewRoute(routeId, key), HttpStatus.OK);
	}

	@GetMapping("/viewall")
	public ResponseEntity<List<Route>> viewAllRouteHandler(@RequestParam String key)
			throws RouteException, UserException {
		return new ResponseEntity<List<Route>>(rService.viewAllRoute(key), HttpStatus.OK);
	}

	@Operation(summary = "List the intermediate stops of a route, in travel order")
	@GetMapping("/{routeId}/stops")
	public ResponseEntity<List<RouteStop>> viewStopsHandler(@PathVariable Integer routeId, @RequestParam String key)
			throws RouteException, UserException {
		return new ResponseEntity<List<RouteStop>>(rService.viewStops(routeId, key), HttpStatus.OK);
	}

	@Operation(summary = "Replace all intermediate stops of a route")
	@PutMapping("/{routeId}/stops")
	public ResponseEntity<Route> replaceStopsHandler(@PathVariable Integer routeId, @RequestBody List<RouteStop> stops,
			@RequestParam String key) throws RouteException, UserException {
		return new ResponseEntity<Route>(rService.replaceStops(routeId, stops, key), HttpStatus.OK);
	}
}

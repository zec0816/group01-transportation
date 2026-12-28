package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.RouteStop;

/** Table access for routes and their stops. */
public class RouteDao {

	private static final String SELECT = "SELECT route_id, route_from, route_to, distance_km, duration_minutes FROM route";

	public long insert(Connection c, Route r) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO route (route_from, route_to, distance_km, duration_minutes) VALUES (?, ?, ?, ?)",
				r.getRouteFrom(), r.getRouteTo(), r.getDistanceKm(), r.getDurationMinutes());
	}

	public void update(Connection c, Route r) throws SQLException {
		Jdbc.update(c, "UPDATE route SET route_from = ?, route_to = ?, distance_km = ?, duration_minutes = ? WHERE route_id = ?",
				r.getRouteFrom(), r.getRouteTo(), r.getDistanceKm(), r.getDurationMinutes(), r.getRouteId());
	}

	public void delete(Connection c, long routeId) throws SQLException {
		Jdbc.update(c, "DELETE FROM route_stop WHERE route_id = ?", routeId);
		Jdbc.update(c, "DELETE FROM route WHERE route_id = ?", routeId);
	}

	public Optional<Route> find(Connection c, long routeId) throws SQLException {
		Optional<Route> route = Jdbc.one(c, SELECT + " WHERE route_id = ?", RouteDao::map, routeId);
		if (route.isPresent()) {
			route.get().setStops(stops(c, routeId));
		}
		return route;
	}

	public List<Route> findAll(Connection c) throws SQLException {
		List<Route> routes = Jdbc.query(c, SELECT + " ORDER BY route_id", RouteDao::map);
		for (Route r : routes) {
			r.setStops(stops(c, r.getRouteId()));
		}
		return routes;
	}

	public Optional<Route> findByEndpoints(Connection c, String from, String to) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE LOWER(route_from) = LOWER(?) AND LOWER(route_to) = LOWER(?)",
				RouteDao::map, from, to);
	}

	/** True when trips or timetables use the route. */
	public boolean inUse(Connection c, long routeId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM trip WHERE route_id = ?", routeId)
				|| Jdbc.exists(c, "SELECT 1 FROM timetable WHERE route_id = ?", routeId);
	}

	// ---------------- stops ----------------

	public List<RouteStop> stops(Connection c, long routeId) throws SQLException {
		return Jdbc.query(c, "SELECT stop_id, route_id, stop_name, stop_order, km_from_origin, minutes_from_origin"
				+ " FROM route_stop WHERE route_id = ? ORDER BY stop_order", RouteDao::mapStop, routeId);
	}

	public long insertStop(Connection c, RouteStop s) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO route_stop (route_id, stop_name, stop_order, km_from_origin, minutes_from_origin)"
				+ " VALUES (?, ?, ?, ?, ?)", s.getRouteId(), s.getStopName(), s.getStopOrder(), s.getKmFromOrigin(),
				s.getMinutesFromOrigin());
	}

	public void updateStopOrder(Connection c, long stopId, int order) throws SQLException {
		Jdbc.update(c, "UPDATE route_stop SET stop_order = ? WHERE stop_id = ?", order, stopId);
	}

	public int deleteStop(Connection c, long routeId, long stopId) throws SQLException {
		return Jdbc.update(c, "DELETE FROM route_stop WHERE route_id = ? AND stop_id = ?", routeId, stopId);
	}

	private static Route map(ResultSet rs) throws SQLException {
		return new Route(rs.getLong("route_id"), rs.getString("route_from"), rs.getString("route_to"),
				Jdbc.getInt(rs, "distance_km"), Jdbc.getInt(rs, "duration_minutes"));
	}

	private static RouteStop mapStop(ResultSet rs) throws SQLException {
		return new RouteStop(rs.getLong("stop_id"), rs.getLong("route_id"), rs.getString("stop_name"),
				rs.getInt("stop_order"), Jdbc.getInt(rs, "km_from_origin"), Jdbc.getInt(rs, "minutes_from_origin"));
	}
}

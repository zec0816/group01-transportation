package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.Trip;
import com.bookmybus.api.model.TripStatus;

/** Table access for trips, including the time-clash queries. */
public class TripDao {

	private static final String SELECT = "SELECT t.*, r.route_from, r.route_to, b.plate_number, d.full_name"
			+ " FROM trip t JOIN route r ON r.route_id = t.route_id JOIN bus b ON b.bus_id = t.bus_id"
			+ " JOIN driver d ON d.driver_id = t.driver_id";

	private static final String UPCOMING = "t.status IN ('SCHEDULED', 'DELAYED')";

	public long insert(Connection c, Trip t) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO trip (route_id, bus_id, driver_id, timetable_id, service_date,"
				+ " scheduled_departure_time, departure_time, arrival_time, status, delay_minutes, status_reason,"
				+ " total_seats, available_seats) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", t.getRouteId(),
				t.getBusId(), t.getDriverId(), t.getTimetableId(), t.getServiceDate(), t.getScheduledDepartureTime(),
				t.getDepartureTime(), t.getArrivalTime(), t.getStatus(), t.getDelayMinutes(), t.getStatusReason(),
				t.getTotalSeats(), t.getAvailableSeats());
	}

	/** Saves the fields that change after scheduling: assignment, times, status and seats. */
	public void update(Connection c, Trip t) throws SQLException {
		Jdbc.update(c, "UPDATE trip SET bus_id = ?, driver_id = ?, departure_time = ?, arrival_time = ?, status = ?,"
				+ " delay_minutes = ?, status_reason = ?, total_seats = ?, available_seats = ? WHERE trip_id = ?",
				t.getBusId(), t.getDriverId(), t.getDepartureTime(), t.getArrivalTime(), t.getStatus(),
				t.getDelayMinutes(), t.getStatusReason(), t.getTotalSeats(), t.getAvailableSeats(), t.getTripId());
	}

	public Optional<Trip> find(Connection c, long tripId) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE t.trip_id = ?", TripDao::map, tripId);
	}

	public List<Trip> findAll(Connection c) throws SQLException {
		return Jdbc.query(c, SELECT + " ORDER BY t.departure_time DESC", TripDao::map);
	}

	public List<Trip> findByDate(Connection c, LocalDate date) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE t.service_date = ? ORDER BY t.departure_time", TripDao::map, date);
	}

	public List<Trip> findUpcomingBetween(Connection c, LocalDateTime from, LocalDateTime to) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE " + UPCOMING + " AND t.departure_time BETWEEN ? AND ?"
				+ " ORDER BY t.departure_time", TripDao::map, from, to);
	}

	public List<Trip> findUpcomingForBus(Connection c, long busId, LocalDateTime after) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE " + UPCOMING + " AND t.bus_id = ? AND t.departure_time > ?"
				+ " ORDER BY t.departure_time", TripDao::map, busId, after);
	}

	public List<Trip> findForDriver(Connection c, long driverId, LocalDateTime from, LocalDateTime to)
			throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE t.driver_id = ? AND t.status <> 'CANCELLED'"
				+ " AND t.departure_time BETWEEN ? AND ? ORDER BY t.departure_time", TripDao::map, driverId, from, to);
	}

	/** Trips of the bus that overlap [start, end), ignoring cancelled trips and the trip being changed. */
	public List<Trip> busClashes(Connection c, long busId, LocalDateTime start, LocalDateTime end, long excludeTripId)
			throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE t.bus_id = ? AND t.status <> 'CANCELLED' AND t.trip_id <> ?"
				+ " AND t.departure_time < ? AND t.arrival_time > ? ORDER BY t.departure_time", TripDao::map, busId,
				excludeTripId, end, start);
	}

	/** Trips of the driver that overlap [start, end), ignoring cancelled trips and the trip being changed. */
	public List<Trip> driverClashes(Connection c, long driverId, LocalDateTime start, LocalDateTime end,
			long excludeTripId) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE t.driver_id = ? AND t.status <> 'CANCELLED' AND t.trip_id <> ?"
				+ " AND t.departure_time < ? AND t.arrival_time > ? ORDER BY t.departure_time", TripDao::map, driverId,
				excludeTripId, end, start);
	}

	public boolean existsForTimetable(Connection c, long timetableId, LocalDate date) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM trip WHERE timetable_id = ? AND service_date = ?", timetableId, date);
	}

	private static Trip map(ResultSet rs) throws SQLException {
		Trip t = new Trip();
		t.setTripId(rs.getLong("trip_id"));
		t.setRouteId(rs.getLong("route_id"));
		t.setRouteFrom(rs.getString("route_from"));
		t.setRouteTo(rs.getString("route_to"));
		t.setBusId(rs.getLong("bus_id"));
		t.setPlateNumber(rs.getString("plate_number"));
		t.setDriverId(rs.getLong("driver_id"));
		t.setDriverName(rs.getString("full_name"));
		t.setTimetableId(Jdbc.getLong(rs, "timetable_id"));
		t.setServiceDate(Jdbc.getDate(rs, "service_date"));
		t.setScheduledDepartureTime(Jdbc.getDateTime(rs, "scheduled_departure_time"));
		t.setDepartureTime(Jdbc.getDateTime(rs, "departure_time"));
		t.setArrivalTime(Jdbc.getDateTime(rs, "arrival_time"));
		t.setStatus(Jdbc.getEnum(rs, "status", TripStatus.class));
		t.setDelayMinutes(rs.getInt("delay_minutes"));
		t.setStatusReason(rs.getString("status_reason"));
		t.setTotalSeats(rs.getInt("total_seats"));
		t.setAvailableSeats(rs.getInt("available_seats"));
		return t;
	}
}

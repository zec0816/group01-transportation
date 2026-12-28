package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.bookmybus.api.model.Timetable;

/** Table access for timetables. Operating days are stored as e.g. "MONDAY,WEDNESDAY,FRIDAY". */
public class TimetableDao {

	private static final String SELECT = "SELECT tt.*, r.route_from, r.route_to, b.plate_number, d.full_name"
			+ " FROM timetable tt JOIN route r ON r.route_id = tt.route_id JOIN bus b ON b.bus_id = tt.bus_id"
			+ " JOIN driver d ON d.driver_id = tt.driver_id";

	public long insert(Connection c, Timetable t) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO timetable (route_id, bus_id, driver_id, departure_time, operating_days,"
				+ " valid_from, valid_to, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", t.getRouteId(), t.getBusId(),
				t.getDriverId(), t.getDepartureTime(), joinDays(t.getOperatingDays()), t.getValidFrom(),
				t.getValidTo(), t.isActive());
	}

	public Optional<Timetable> find(Connection c, long timetableId) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE tt.timetable_id = ?", TimetableDao::map, timetableId);
	}

	public List<Timetable> findAll(Connection c) throws SQLException {
		return Jdbc.query(c, SELECT + " ORDER BY tt.timetable_id", TimetableDao::map);
	}

	public void setActive(Connection c, long timetableId, boolean active) throws SQLException {
		Jdbc.update(c, "UPDATE timetable SET active = ? WHERE timetable_id = ?", active, timetableId);
	}

	public void delete(Connection c, long timetableId) throws SQLException {
		Jdbc.update(c, "DELETE FROM timetable WHERE timetable_id = ?", timetableId);
	}

	public boolean hasTrips(Connection c, long timetableId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM trip WHERE timetable_id = ?", timetableId);
	}

	static String joinDays(Set<DayOfWeek> days) {
		return days.stream().sorted().map(DayOfWeek::name).collect(Collectors.joining(","));
	}

	static Set<DayOfWeek> splitDays(String days) {
		Set<DayOfWeek> set = EnumSet.noneOf(DayOfWeek.class);
		Arrays.stream(days.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(DayOfWeek::valueOf)
				.forEach(set::add);
		return set;
	}

	private static Timetable map(ResultSet rs) throws SQLException {
		Timetable t = new Timetable();
		t.setTimetableId(rs.getLong("timetable_id"));
		t.setRouteId(rs.getLong("route_id"));
		t.setRouteName(rs.getString("route_from") + " -> " + rs.getString("route_to"));
		t.setBusId(rs.getLong("bus_id"));
		t.setPlateNumber(rs.getString("plate_number"));
		t.setDriverId(rs.getLong("driver_id"));
		t.setDriverName(rs.getString("full_name"));
		t.setDepartureTime(Jdbc.getTime(rs, "departure_time"));
		t.setOperatingDays(splitDays(rs.getString("operating_days")));
		t.setValidFrom(Jdbc.getDate(rs, "valid_from"));
		t.setValidTo(Jdbc.getDate(rs, "valid_to"));
		t.setActive(rs.getBoolean("active"));
		return t;
	}
}

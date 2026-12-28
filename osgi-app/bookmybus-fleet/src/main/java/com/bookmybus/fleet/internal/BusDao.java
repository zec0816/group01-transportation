package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.BusStatus;
import com.bookmybus.api.model.BusType;

/** Table access for buses. */
public class BusDao {

	private static final String SELECT = "SELECT b.*, l.name AS layout_name FROM bus b"
			+ " LEFT JOIN seat_layout l ON l.layout_id = b.seat_layout_id";

	public long insert(Connection c, Bus b) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO bus (plate_number, bus_name, bus_type, seat_layout_id, seats, status,"
				+ " road_tax_expiry, permit_expiry, last_service_date, next_service_due) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
				b.getPlateNumber(), b.getBusName(), b.getBusType(), b.getSeatLayoutId(), b.getSeats(), b.getStatus(),
				b.getRoadTaxExpiry(), b.getPermitExpiry(), b.getLastServiceDate(), b.getNextServiceDue());
	}

	public void update(Connection c, Bus b) throws SQLException {
		Jdbc.update(c, "UPDATE bus SET plate_number = ?, bus_name = ?, bus_type = ?, seat_layout_id = ?, seats = ?,"
				+ " status = ?, road_tax_expiry = ?, permit_expiry = ?, last_service_date = ?, next_service_due = ?"
				+ " WHERE bus_id = ?", b.getPlateNumber(), b.getBusName(), b.getBusType(), b.getSeatLayoutId(),
				b.getSeats(), b.getStatus(), b.getRoadTaxExpiry(), b.getPermitExpiry(), b.getLastServiceDate(),
				b.getNextServiceDue(), b.getBusId());
	}

	public void delete(Connection c, long busId) throws SQLException {
		Jdbc.update(c, "DELETE FROM maintenance_record WHERE bus_id = ?", busId);
		Jdbc.update(c, "DELETE FROM bus WHERE bus_id = ?", busId);
	}

	public Optional<Bus> find(Connection c, long busId) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE b.bus_id = ?", BusDao::map, busId);
	}

	public Optional<Bus> findByPlate(Connection c, String plate) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE b.plate_number = ?", BusDao::map, plate);
	}

	public List<Bus> findAll(Connection c) throws SQLException {
		return Jdbc.query(c, SELECT + " ORDER BY b.bus_id", BusDao::map);
	}

	public List<Bus> findByType(Connection c, BusType type) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE b.bus_type = ? ORDER BY b.bus_id", BusDao::map, type);
	}

	public boolean hasTripsOrTimetables(Connection c, long busId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM trip WHERE bus_id = ?", busId)
				|| Jdbc.exists(c, "SELECT 1 FROM timetable WHERE bus_id = ?", busId);
	}

	private static Bus map(ResultSet rs) throws SQLException {
		Bus b = new Bus();
		b.setBusId(rs.getLong("bus_id"));
		b.setPlateNumber(rs.getString("plate_number"));
		b.setBusName(rs.getString("bus_name"));
		b.setBusType(Jdbc.getEnum(rs, "bus_type", BusType.class));
		b.setSeatLayoutId(Jdbc.getLong(rs, "seat_layout_id"));
		b.setSeatLayoutName(rs.getString("layout_name"));
		b.setSeats(rs.getInt("seats"));
		b.setStatus(Jdbc.getEnum(rs, "status", BusStatus.class));
		b.setRoadTaxExpiry(Jdbc.getDate(rs, "road_tax_expiry"));
		b.setPermitExpiry(Jdbc.getDate(rs, "permit_expiry"));
		b.setLastServiceDate(Jdbc.getDate(rs, "last_service_date"));
		b.setNextServiceDue(Jdbc.getDate(rs, "next_service_due"));
		return b;
	}
}

package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.MaintenanceRecord;
import com.bookmybus.api.model.MaintenanceType;

/** Table access for workshop records. */
public class MaintenanceDao {

	private static final String SELECT = "SELECT m.*, b.plate_number FROM maintenance_record m"
			+ " JOIN bus b ON b.bus_id = m.bus_id";

	public long insert(Connection c, MaintenanceRecord m) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO maintenance_record (bus_id, maintenance_type, description, start_date,"
				+ " expected_end_date) VALUES (?, ?, ?, ?, ?)", m.getBusId(), m.getMaintenanceType(),
				m.getDescription(), m.getStartDate(), m.getExpectedEndDate());
	}

	public void complete(Connection c, MaintenanceRecord m) throws SQLException {
		Jdbc.update(c, "UPDATE maintenance_record SET completed_date = ?, cost = ? WHERE record_id = ?",
				m.getCompletedDate(), m.getCost(), m.getRecordId());
	}

	public Optional<MaintenanceRecord> find(Connection c, long recordId) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE m.record_id = ?", MaintenanceDao::map, recordId);
	}

	public List<MaintenanceRecord> findByBus(Connection c, long busId) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE m.bus_id = ? ORDER BY m.start_date DESC, m.record_id DESC",
				MaintenanceDao::map, busId);
	}

	private static MaintenanceRecord map(ResultSet rs) throws SQLException {
		MaintenanceRecord m = new MaintenanceRecord();
		m.setRecordId(rs.getLong("record_id"));
		m.setBusId(rs.getLong("bus_id"));
		m.setPlateNumber(rs.getString("plate_number"));
		m.setMaintenanceType(Jdbc.getEnum(rs, "maintenance_type", MaintenanceType.class));
		m.setDescription(rs.getString("description"));
		m.setStartDate(Jdbc.getDate(rs, "start_date"));
		m.setExpectedEndDate(Jdbc.getDate(rs, "expected_end_date"));
		m.setCompletedDate(Jdbc.getDate(rs, "completed_date"));
		m.setCost(rs.getBigDecimal("cost"));
		return m;
	}
}

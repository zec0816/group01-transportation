package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.DriverStatus;

/** Table access for drivers. */
public class DriverDao {

	private static final String SELECT = "SELECT driver_id, full_name, licence_number, licence_expiry, phone, status FROM driver";

	public long insert(Connection c, Driver d) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO driver (full_name, licence_number, licence_expiry, phone, status) VALUES (?, ?, ?, ?, ?)",
				d.getFullName(), d.getLicenceNumber(), d.getLicenceExpiry(), d.getPhone(), d.getStatus());
	}

	public void update(Connection c, Driver d) throws SQLException {
		Jdbc.update(c, "UPDATE driver SET full_name = ?, licence_number = ?, licence_expiry = ?, phone = ?, status = ?"
				+ " WHERE driver_id = ?", d.getFullName(), d.getLicenceNumber(), d.getLicenceExpiry(), d.getPhone(),
				d.getStatus(), d.getDriverId());
	}

	public void delete(Connection c, long driverId) throws SQLException {
		Jdbc.update(c, "DELETE FROM driver WHERE driver_id = ?", driverId);
	}

	public Optional<Driver> find(Connection c, long driverId) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE driver_id = ?", DriverDao::map, driverId);
	}

	public Optional<Driver> findByLicence(Connection c, String licence) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE licence_number = ?", DriverDao::map, licence);
	}

	public List<Driver> findAll(Connection c) throws SQLException {
		return Jdbc.query(c, SELECT + " ORDER BY driver_id", DriverDao::map);
	}

	public List<Driver> findByStatus(Connection c, DriverStatus status) throws SQLException {
		return Jdbc.query(c, SELECT + " WHERE status = ? ORDER BY driver_id", DriverDao::map, status);
	}

	public boolean hasTripsOrTimetables(Connection c, long driverId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM trip WHERE driver_id = ?", driverId)
				|| Jdbc.exists(c, "SELECT 1 FROM timetable WHERE driver_id = ?", driverId);
	}

	private static Driver map(ResultSet rs) throws SQLException {
		Driver d = new Driver();
		d.setDriverId(rs.getLong("driver_id"));
		d.setFullName(rs.getString("full_name"));
		d.setLicenceNumber(rs.getString("licence_number"));
		d.setLicenceExpiry(Jdbc.getDate(rs, "licence_expiry"));
		d.setPhone(rs.getString("phone"));
		d.setStatus(Jdbc.getEnum(rs, "status", DriverStatus.class));
		return d;
	}
}

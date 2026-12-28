package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.LayoutType;
import com.bookmybus.api.model.SeatLayout;

/** Table access for seat layout templates. */
public class SeatLayoutDao {

	private static final String SELECT = "SELECT layout_id, name, layout_type, row_count, back_row_seats FROM seat_layout";

	public long insert(Connection c, SeatLayout l) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO seat_layout (name, layout_type, row_count, back_row_seats) VALUES (?, ?, ?, ?)",
				l.getName(), l.getLayoutType(), l.getRowCount(), l.getBackRowSeats());
	}

	public Optional<SeatLayout> find(Connection c, long layoutId) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE layout_id = ?", SeatLayoutDao::map, layoutId);
	}

	public Optional<SeatLayout> findByName(Connection c, String name) throws SQLException {
		return Jdbc.one(c, SELECT + " WHERE LOWER(name) = LOWER(?)", SeatLayoutDao::map, name);
	}

	public List<SeatLayout> findAll(Connection c) throws SQLException {
		return Jdbc.query(c, SELECT + " ORDER BY layout_id", SeatLayoutDao::map);
	}

	public boolean usedByBuses(Connection c, long layoutId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM bus WHERE seat_layout_id = ?", layoutId);
	}

	public void delete(Connection c, long layoutId) throws SQLException {
		Jdbc.update(c, "DELETE FROM seat_layout WHERE layout_id = ?", layoutId);
	}

	private static SeatLayout map(ResultSet rs) throws SQLException {
		return new SeatLayout(rs.getLong("layout_id"), rs.getString("name"),
				Jdbc.getEnum(rs, "layout_type", LayoutType.class), rs.getInt("row_count"), rs.getInt("back_row_seats"));
	}
}

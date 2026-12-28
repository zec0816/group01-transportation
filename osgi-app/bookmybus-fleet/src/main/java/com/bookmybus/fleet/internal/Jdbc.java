package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Small JDBC helpers. Every statement is a PreparedStatement, so input is never pasted into SQL. */
public final class Jdbc {

	@FunctionalInterface
	public interface RowMapper<T> {
		T map(ResultSet rs) throws SQLException;
	}

	private Jdbc() {
	}

	/** Runs an INSERT and returns the generated id. */
	public static long insert(Connection c, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			bind(ps, params);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (!keys.next()) {
					throw new SQLException("No id was generated for: " + sql);
				}
				return keys.getLong(1);
			}
		}
	}

	public static int update(Connection c, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			bind(ps, params);
			return ps.executeUpdate();
		}
	}

	public static <T> List<T> query(Connection c, String sql, RowMapper<T> mapper, Object... params)
			throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				List<T> rows = new ArrayList<>();
				while (rs.next()) {
					rows.add(mapper.map(rs));
				}
				return rows;
			}
		}
	}

	public static <T> Optional<T> one(Connection c, String sql, RowMapper<T> mapper, Object... params)
			throws SQLException {
		List<T> rows = query(c, sql, mapper, params);
		return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
	}

	public static boolean exists(Connection c, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	private static void bind(PreparedStatement ps, Object... params) throws SQLException {
		for (int i = 0; i < params.length; i++) {
			Object value = params[i];
			if (value instanceof Enum<?> e) {
				ps.setString(i + 1, e.name());
			} else {
				ps.setObject(i + 1, value);
			}
		}
	}

	// ---------------- reading nullable columns ----------------

	public static Long getLong(ResultSet rs, String column) throws SQLException {
		long value = rs.getLong(column);
		return rs.wasNull() ? null : value;
	}

	public static Integer getInt(ResultSet rs, String column) throws SQLException {
		int value = rs.getInt(column);
		return rs.wasNull() ? null : value;
	}

	public static LocalDate getDate(ResultSet rs, String column) throws SQLException {
		return rs.getObject(column, LocalDate.class);
	}

	public static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
		return rs.getObject(column, LocalDateTime.class);
	}

	public static LocalTime getTime(ResultSet rs, String column) throws SQLException {
		return rs.getObject(column, LocalTime.class);
	}

	public static <E extends Enum<E>> E getEnum(ResultSet rs, String column, Class<E> type) throws SQLException {
		String value = rs.getString(column);
		return value == null ? null : Enum.valueOf(type, value);
	}
}

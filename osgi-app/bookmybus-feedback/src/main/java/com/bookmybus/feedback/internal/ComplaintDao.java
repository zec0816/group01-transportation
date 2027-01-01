package com.bookmybus.feedback.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.dto.ComplaintRequest;
import com.bookmybus.api.model.ComplaintCategory;
import com.bookmybus.api.model.ComplaintStatus;
import com.bookmybus.api.model.ComplaintTicket;

/** Reads and writes the complaint_ticket table. */
public final class ComplaintDao {

	public long insert(Connection c, ComplaintRequest r, LocalDateTime at) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO complaint_ticket (user_id, trip_id, category, subject, description, status,"
				+ " created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", r.userId(), r.tripId(), r.category(),
				r.subject().trim(), r.description().trim(), ComplaintStatus.OPEN, at, at);
	}

	public void update(Connection c, Long ticketId, ComplaintStatus status, String note, LocalDateTime at)
			throws SQLException {
		Jdbc.update(c, "UPDATE complaint_ticket SET status = ?, staff_note = ?, updated_at = ? WHERE ticket_id = ?",
				status, note, at, ticketId);
	}

	public Optional<ComplaintTicket> find(Connection c, Long ticketId) throws SQLException {
		return Jdbc.one(c, "SELECT * FROM complaint_ticket WHERE ticket_id = ?", ComplaintDao::map, ticketId);
	}

	/** Null filters are ignored. */
	public List<ComplaintTicket> findAll(Connection c, Long userId, ComplaintStatus status) throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT * FROM complaint_ticket WHERE 1 = 1");
		List<Object> params = new ArrayList<>();
		if (userId != null) {
			sql.append(" AND user_id = ?");
			params.add(userId);
		}
		if (status != null) {
			sql.append(" AND status = ?");
			params.add(status);
		}
		sql.append(" ORDER BY created_at DESC, ticket_id DESC");
		return Jdbc.query(c, sql.toString(), ComplaintDao::map, params.toArray());
	}

	/** Tickets that still need work: OPEN or IN_PROGRESS. */
	public int countUnresolved(Connection c) throws SQLException {
		return Jdbc.one(c, "SELECT COUNT(*) AS n FROM complaint_ticket WHERE status IN (?, ?)", rs -> rs.getInt("n"),
				ComplaintStatus.OPEN, ComplaintStatus.IN_PROGRESS).orElse(0);
	}

	private static ComplaintTicket map(ResultSet rs) throws SQLException {
		return new ComplaintTicket(rs.getLong("ticket_id"), rs.getLong("user_id"), Jdbc.getLong(rs, "trip_id"),
				Jdbc.getEnum(rs, "category", ComplaintCategory.class), rs.getString("subject"),
				rs.getString("description"), Jdbc.getEnum(rs, "status", ComplaintStatus.class),
				rs.getString("staff_note"), Jdbc.getDateTime(rs, "created_at"), Jdbc.getDateTime(rs, "updated_at"));
	}
}

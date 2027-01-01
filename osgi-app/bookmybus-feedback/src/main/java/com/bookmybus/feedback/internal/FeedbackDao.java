package com.bookmybus.feedback.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.bookmybus.api.model.Feedback;

/** Reads and writes the feedback table. */
public final class FeedbackDao {

	/** Number of reviews and their average rating; the average is null when there are none. */
	public record Rating(int reviews, Double average) {
	}

	public long insert(Connection c, Feedback f) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO feedback (user_id, trip_id, driver_id, driver_rating, service_rating,"
				+ " overall_rating, comments, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", f.userId(), f.tripId(),
				f.driverId(), f.driverRating(), f.serviceRating(), f.overallRating(), f.comments(), f.createdAt());
	}

	public void update(Connection c, Long feedbackId, int driverRating, int serviceRating, int overallRating,
			String comments, LocalDateTime at) throws SQLException {
		Jdbc.update(c, "UPDATE feedback SET driver_rating = ?, service_rating = ?, overall_rating = ?, comments = ?,"
				+ " updated_at = ? WHERE feedback_id = ?", driverRating, serviceRating, overallRating, comments, at,
				feedbackId);
	}

	public void reply(Connection c, Long feedbackId, String reply, LocalDateTime at) throws SQLException {
		Jdbc.update(c, "UPDATE feedback SET reply = ?, replied_at = ? WHERE feedback_id = ?", reply, at, feedbackId);
	}

	public Optional<Feedback> find(Connection c, Long feedbackId) throws SQLException {
		return Jdbc.one(c, "SELECT * FROM feedback WHERE feedback_id = ?", FeedbackDao::map, feedbackId);
	}

	public boolean exists(Connection c, Long userId, Long tripId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM feedback WHERE user_id = ? AND trip_id = ?", userId, tripId);
	}

	/** Null filters are ignored. */
	public List<Feedback> findAll(Connection c, Long userId, Long tripId, Long driverId, boolean unansweredOnly)
			throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT * FROM feedback WHERE 1 = 1");
		List<Object> params = new ArrayList<>();
		if (userId != null) {
			sql.append(" AND user_id = ?");
			params.add(userId);
		}
		if (tripId != null) {
			sql.append(" AND trip_id = ?");
			params.add(tripId);
		}
		if (driverId != null) {
			sql.append(" AND driver_id = ?");
			params.add(driverId);
		}
		if (unansweredOnly) {
			sql.append(" AND reply IS NULL");
		}
		sql.append(" ORDER BY created_at DESC, feedback_id DESC");
		return Jdbc.query(c, sql.toString(), FeedbackDao::map, params.toArray());
	}

	public Rating driverRating(Connection c, Long driverId, LocalDateTime since) throws SQLException {
		return Jdbc.one(c, "SELECT COUNT(*) AS reviews, AVG(driver_rating * 1.0) AS average FROM feedback"
				+ " WHERE driver_id = ? AND created_at >= ?", FeedbackDao::rating, driverId, since).orElseThrow();
	}

	/** Reviews written in [from, before). */
	public Rating overallRating(Connection c, LocalDateTime from, LocalDateTime before) throws SQLException {
		return Jdbc.one(c, "SELECT COUNT(*) AS reviews, AVG(overall_rating * 1.0) AS average FROM feedback"
				+ " WHERE created_at >= ? AND created_at < ?", FeedbackDao::rating, from, before).orElseThrow();
	}

	private static Rating rating(ResultSet rs) throws SQLException {
		int reviews = rs.getInt("reviews");
		double average = rs.getDouble("average");
		return new Rating(reviews, rs.wasNull() ? null : Double.valueOf(average));
	}

	private static Feedback map(ResultSet rs) throws SQLException {
		return new Feedback(rs.getLong("feedback_id"), rs.getLong("user_id"), rs.getLong("trip_id"),
				rs.getLong("driver_id"), rs.getInt("driver_rating"), rs.getInt("service_rating"),
				rs.getInt("overall_rating"), rs.getString("comments"), Jdbc.getDateTime(rs, "created_at"),
				Jdbc.getDateTime(rs, "updated_at"), rs.getString("reply"), Jdbc.getDateTime(rs, "replied_at"));
	}
}

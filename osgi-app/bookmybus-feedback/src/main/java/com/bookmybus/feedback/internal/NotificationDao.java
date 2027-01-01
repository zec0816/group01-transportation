package com.bookmybus.feedback.internal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import com.bookmybus.api.model.Notification;
import com.bookmybus.api.model.NotificationType;

/** Reads and writes the notification table. */
public final class NotificationDao {

	public long insert(Connection c, Long userId, NotificationType type, String message, Long tripId,
			LocalDateTime at) throws SQLException {
		return Jdbc.insert(c, "INSERT INTO notification (user_id, notification_type, message, trip_id, created_at)"
				+ " VALUES (?, ?, ?, ?, ?)", userId, type, message, tripId, at);
	}

	public boolean alreadySent(Connection c, Long userId, Long tripId, NotificationType type) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM notification WHERE user_id = ? AND trip_id = ? AND notification_type = ?",
				userId, tripId, type);
	}

	public List<Notification> findByUser(Connection c, Long userId, boolean unreadOnly) throws SQLException {
		return Jdbc.query(c, "SELECT * FROM notification WHERE user_id = ?" + (unreadOnly ? " AND read_at IS NULL" : "")
				+ " ORDER BY created_at DESC, notification_id DESC", NotificationDao::map, userId);
	}

	public boolean belongsTo(Connection c, Long notificationId, Long userId) throws SQLException {
		return Jdbc.exists(c, "SELECT 1 FROM notification WHERE notification_id = ? AND user_id = ?", notificationId,
				userId);
	}

	/** Returns how many unread notifications were marked. */
	public int markRead(Connection c, Long userId, Long notificationId, LocalDateTime at) throws SQLException {
		String sql = "UPDATE notification SET read_at = ? WHERE user_id = ? AND read_at IS NULL";
		return notificationId == null ? Jdbc.update(c, sql, at, userId)
				: Jdbc.update(c, sql + " AND notification_id = ?", at, userId, notificationId);
	}

	private static Notification map(ResultSet rs) throws SQLException {
		return new Notification(rs.getLong("notification_id"), rs.getLong("user_id"),
				Jdbc.getEnum(rs, "notification_type", NotificationType.class), rs.getString("message"),
				Jdbc.getLong(rs, "trip_id"), Jdbc.getDateTime(rs, "created_at"), Jdbc.getDateTime(rs, "read_at"));
	}
}

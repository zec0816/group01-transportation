package com.bookmybus.feedback.internal;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates the Module 5 tables when they do not exist yet, in plain SQL that runs on MySQL 8 and on
 * H2 in MySQL mode. Trips, drivers and users belong to other modules, so they are referenced by id
 * without foreign keys: this bundle never depends on another bundle's tables.
 */
public final class Schema {

	private static final String[] TABLES = {
			"""
			CREATE TABLE IF NOT EXISTS feedback (
			  feedback_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  user_id BIGINT NOT NULL,
			  trip_id BIGINT NOT NULL,
			  driver_id BIGINT NOT NULL,
			  driver_rating INT NOT NULL,
			  service_rating INT NOT NULL,
			  overall_rating INT NOT NULL,
			  comments VARCHAR(1000),
			  created_at DATETIME NOT NULL,
			  updated_at DATETIME,
			  reply VARCHAR(1000),
			  replied_at DATETIME,
			  CONSTRAINT uq_feedback_user_trip UNIQUE (user_id, trip_id)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS notification (
			  notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  user_id BIGINT NOT NULL,
			  notification_type VARCHAR(30) NOT NULL,
			  message VARCHAR(1000) NOT NULL,
			  trip_id BIGINT,
			  created_at DATETIME NOT NULL,
			  read_at DATETIME,
			  CONSTRAINT uq_notification_trip UNIQUE (user_id, trip_id, notification_type)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS complaint_ticket (
			  ticket_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  user_id BIGINT NOT NULL,
			  trip_id BIGINT,
			  category VARCHAR(20) NOT NULL,
			  subject VARCHAR(150) NOT NULL,
			  description VARCHAR(1000) NOT NULL,
			  status VARCHAR(20) NOT NULL,
			  staff_note VARCHAR(1000),
			  created_at DATETIME NOT NULL,
			  updated_at DATETIME NOT NULL
			)""" };

	private Schema() {
	}

	public static void create(Connection c) throws SQLException {
		try (Statement statement = c.createStatement()) {
			for (String ddl : TABLES) {
				statement.execute(ddl);
			}
		}
	}
}

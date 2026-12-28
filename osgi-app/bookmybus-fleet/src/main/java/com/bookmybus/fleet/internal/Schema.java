package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates the Module 2 tables when they do not exist yet. Written in plain SQL that
 * runs on MySQL 8 (and on H2 in MySQL mode for the tests).
 */
public final class Schema {

	private static final String[] TABLES = {
			"""
			CREATE TABLE IF NOT EXISTS route (
			  route_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  route_from VARCHAR(100) NOT NULL,
			  route_to VARCHAR(100) NOT NULL,
			  distance_km INT,
			  duration_minutes INT,
			  CONSTRAINT uq_route UNIQUE (route_from, route_to)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS route_stop (
			  stop_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  route_id BIGINT NOT NULL,
			  stop_name VARCHAR(100) NOT NULL,
			  stop_order INT NOT NULL,
			  km_from_origin INT,
			  minutes_from_origin INT,
			  CONSTRAINT fk_stop_route FOREIGN KEY (route_id) REFERENCES route (route_id) ON DELETE CASCADE
			)""",
			"""
			CREATE TABLE IF NOT EXISTS seat_layout (
			  layout_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  name VARCHAR(100) NOT NULL,
			  layout_type VARCHAR(20) NOT NULL,
			  row_count INT NOT NULL,
			  back_row_seats INT NOT NULL DEFAULT 0,
			  CONSTRAINT uq_layout_name UNIQUE (name)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS bus (
			  bus_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  plate_number VARCHAR(20) NOT NULL,
			  bus_name VARCHAR(100),
			  bus_type VARCHAR(20),
			  seat_layout_id BIGINT,
			  seats INT NOT NULL,
			  status VARCHAR(20) NOT NULL,
			  road_tax_expiry DATE,
			  permit_expiry DATE,
			  last_service_date DATE,
			  next_service_due DATE,
			  CONSTRAINT uq_bus_plate UNIQUE (plate_number),
			  CONSTRAINT fk_bus_layout FOREIGN KEY (seat_layout_id) REFERENCES seat_layout (layout_id)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS driver (
			  driver_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  full_name VARCHAR(100) NOT NULL,
			  licence_number VARCHAR(30) NOT NULL,
			  licence_expiry DATE NOT NULL,
			  phone VARCHAR(15),
			  status VARCHAR(20) NOT NULL,
			  CONSTRAINT uq_driver_licence UNIQUE (licence_number)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS timetable (
			  timetable_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  route_id BIGINT NOT NULL,
			  bus_id BIGINT NOT NULL,
			  driver_id BIGINT NOT NULL,
			  departure_time TIME NOT NULL,
			  operating_days VARCHAR(80) NOT NULL,
			  valid_from DATE NOT NULL,
			  valid_to DATE NOT NULL,
			  active BOOLEAN NOT NULL,
			  CONSTRAINT fk_tt_route FOREIGN KEY (route_id) REFERENCES route (route_id),
			  CONSTRAINT fk_tt_bus FOREIGN KEY (bus_id) REFERENCES bus (bus_id),
			  CONSTRAINT fk_tt_driver FOREIGN KEY (driver_id) REFERENCES driver (driver_id)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS trip (
			  trip_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  route_id BIGINT NOT NULL,
			  bus_id BIGINT NOT NULL,
			  driver_id BIGINT NOT NULL,
			  timetable_id BIGINT,
			  service_date DATE NOT NULL,
			  scheduled_departure_time DATETIME NOT NULL,
			  departure_time DATETIME NOT NULL,
			  arrival_time DATETIME NOT NULL,
			  status VARCHAR(20) NOT NULL,
			  delay_minutes INT NOT NULL DEFAULT 0,
			  status_reason VARCHAR(255),
			  total_seats INT NOT NULL,
			  available_seats INT NOT NULL,
			  CONSTRAINT fk_trip_route FOREIGN KEY (route_id) REFERENCES route (route_id),
			  CONSTRAINT fk_trip_bus FOREIGN KEY (bus_id) REFERENCES bus (bus_id),
			  CONSTRAINT fk_trip_driver FOREIGN KEY (driver_id) REFERENCES driver (driver_id),
			  CONSTRAINT fk_trip_timetable FOREIGN KEY (timetable_id) REFERENCES timetable (timetable_id)
			)""",
			"""
			CREATE TABLE IF NOT EXISTS maintenance_record (
			  record_id BIGINT AUTO_INCREMENT PRIMARY KEY,
			  bus_id BIGINT NOT NULL,
			  maintenance_type VARCHAR(20) NOT NULL,
			  description VARCHAR(255),
			  start_date DATE NOT NULL,
			  expected_end_date DATE,
			  completed_date DATE,
			  cost DECIMAL(10, 2),
			  CONSTRAINT fk_maint_bus FOREIGN KEY (bus_id) REFERENCES bus (bus_id)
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

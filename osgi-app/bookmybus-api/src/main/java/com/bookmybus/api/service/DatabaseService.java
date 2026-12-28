package com.bookmybus.api.service;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Shared persistence service (bundle bookmybus-persistence). It is the only bundle that
 * knows the database URL and credentials; business bundles get connections from it.
 */
public interface DatabaseService {

	/** A new connection; the caller must close it (try-with-resources). */
	Connection getConnection() throws SQLException;

	/** A statement on a new connection; the caller must close statement.getConnection() when done. */
	Statement createStatement() throws SQLException;

	/** Runs a query and returns a disconnected copy of the result, so no connection is left open. */
	ResultSet executeQuery(String sql) throws SQLException;

	/** Runs an INSERT, UPDATE, DELETE or DDL statement and returns the affected row count. */
	int executeUpdate(String sql) throws SQLException;
}

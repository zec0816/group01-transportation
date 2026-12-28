package com.bookmybus.persistence;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.bookmybus.api.service.DatabaseService;

/**
 * Provides {@link DatabaseService} over JDBC to MySQL 8.
 *
 * Settings come from OSGi Configuration Admin (PID com.bookmybus.persistence, file
 * etc/com.bookmybus.persistence.cfg in Karaf) and can be changed while running.
 * The password is never stored in code: when the configuration has none, the
 * DB_PASSWORD environment variable is used.
 */
@Component(service = DatabaseService.class, configurationPid = "com.bookmybus.persistence")
@Designate(ocd = DatabaseServiceImpl.Config.class)
public class DatabaseServiceImpl implements DatabaseService {

	@ObjectClassDefinition(name = "BookMyBus database", description = "JDBC connection settings")
	public @interface Config {

		@AttributeDefinition(description = "JDBC URL")
		String url() default "jdbc:mysql://localhost:3306/bookmybus?createDatabaseIfNotExist=true";

		@AttributeDefinition(description = "Database user; empty = DB_USERNAME environment variable or root")
		String user() default "";

		@AttributeDefinition(type = org.osgi.service.metatype.annotations.AttributeType.PASSWORD,
				description = "Database password; empty = DB_PASSWORD environment variable")
		String password() default "";
	}

	private static final Logger LOG = LoggerFactory.getLogger(DatabaseServiceImpl.class);

	/** Used directly instead of DriverManager, which cannot see drivers inside OSGi bundles. */
	private final Driver driver = new com.mysql.cj.jdbc.Driver();

	private volatile String url;
	private volatile Properties credentials;

	public DatabaseServiceImpl() throws SQLException {
	}

	@Activate
	@Modified
	void configure(Config config) {
		url = config.url();
		Properties props = new Properties();
		props.setProperty("user", firstNonBlank(config.user(), System.getenv("DB_USERNAME"), "root"));
		props.setProperty("password", firstNonBlank(config.password(), System.getenv("DB_PASSWORD"), ""));
		credentials = props;
		LOG.info("DatabaseService ready for {} as {}", url, props.getProperty("user"));
	}

	@Override
	public Connection getConnection() throws SQLException {
		Connection connection = driver.connect(url, credentials);
		if (connection == null) {
			throw new SQLException("The MySQL driver does not accept the URL " + url);
		}
		return connection;
	}

	@Override
	public Statement createStatement() throws SQLException {
		Connection connection = getConnection();
		try {
			return connection.createStatement();
		} catch (SQLException e) {
			connection.close();
			throw e;
		}
	}

	@Override
	public ResultSet executeQuery(String sql) throws SQLException {
		try (Connection connection = getConnection();
				Statement statement = connection.createStatement();
				ResultSet rs = statement.executeQuery(sql)) {
			CachedRowSet copy = RowSetProvider.newFactory().createCachedRowSet();
			copy.populate(rs);
			return copy;
		}
	}

	@Override
	public int executeUpdate(String sql) throws SQLException {
		try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
			return statement.executeUpdate(sql);
		}
	}

	private static String firstNonBlank(String... values) {
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				return value;
			}
		}
		return "";
	}
}

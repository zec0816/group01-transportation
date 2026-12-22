package com.masai.service;

import java.time.LocalDateTime;
import java.util.List;

import com.masai.exception.DriverException;
import com.masai.exception.UserException;
import com.masai.model.Driver;
import com.masai.model.Trip;

/** Module 2 - PROVIDED interface: drivers as proper records (replaces free-text driver name). */
public interface DriverService {

	Driver addDriver(Driver driver, String key) throws DriverException, UserException;

	Driver updateDriver(Integer driverId, Driver driver, String key) throws DriverException, UserException;

	Driver deleteDriver(Integer driverId, String key) throws DriverException, UserException;

	Driver viewDriver(Integer driverId, String key) throws DriverException, UserException;

	List<Driver> viewAllDrivers(String key) throws UserException;

	/** Active drivers with a valid licence and no trip clash in [from, to]. */
	List<Driver> availableDrivers(LocalDateTime from, LocalDateTime to, String key) throws DriverException, UserException;

	/** A driver's duty roster: trips between two times. */
	List<Trip> driverSchedule(Integer driverId, LocalDateTime from, LocalDateTime to, String key)
			throws DriverException, UserException;
}

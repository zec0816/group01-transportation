package com.bookmybus.fleet.internal;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.BusStatus;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.DriverStatus;
import com.bookmybus.api.model.MaintenanceRecord;

/**
 * Whether a bus or driver may be put on the road on a date. A bus is blocked when it is
 * retired, its road tax or operating permit is missing or expired, its service is
 * overdue, or a workshop record covers the date. A driver is blocked when not ACTIVE
 * or the licence is missing or expired.
 */
public class ComplianceRules {

	private final MaintenanceDao maintenanceDao;

	public ComplianceRules(MaintenanceDao maintenanceDao) {
		this.maintenanceDao = maintenanceDao;
	}

	public List<String> busIssues(Connection c, Bus bus, LocalDate date) throws SQLException {
		List<String> issues = new ArrayList<>();
		String plate = bus.getPlateNumber();
		if (bus.getStatus() == BusStatus.RETIRED) {
			issues.add("Bus " + plate + " is retired");
		}
		if (bus.getRoadTaxExpiry() == null) {
			issues.add("Bus " + plate + " has no road tax expiry on record");
		} else if (bus.getRoadTaxExpiry().isBefore(date)) {
			issues.add("Bus " + plate + " road tax expired on " + bus.getRoadTaxExpiry());
		}
		if (bus.getPermitExpiry() == null) {
			issues.add("Bus " + plate + " has no operating permit expiry on record");
		} else if (bus.getPermitExpiry().isBefore(date)) {
			issues.add("Bus " + plate + " operating permit expired on " + bus.getPermitExpiry());
		}
		if (bus.getNextServiceDue() != null && bus.getNextServiceDue().isBefore(date)) {
			issues.add("Bus " + plate + " service was due on " + bus.getNextServiceDue());
		}
		if (bus.getBusId() != null) {
			for (MaintenanceRecord record : maintenanceDao.findByBus(c, bus.getBusId())) {
				if (record.blocks(date)) {
					issues.add("Bus " + plate + " is in maintenance (" + record.getMaintenanceType() + ", record #"
							+ record.getRecordId() + ") on " + date);
				}
			}
		}
		return issues;
	}

	public List<String> driverIssues(Driver driver, LocalDate date) {
		List<String> issues = new ArrayList<>();
		if (driver.getStatus() != DriverStatus.ACTIVE) {
			issues.add("Driver " + driver.getFullName() + " is " + driver.getStatus());
		}
		if (driver.getLicenceExpiry() == null) {
			issues.add("Driver " + driver.getFullName() + " has no licence expiry on record");
		} else if (driver.getLicenceExpiry().isBefore(date)) {
			issues.add("Driver " + driver.getFullName() + " licence expired on " + driver.getLicenceExpiry());
		}
		return issues;
	}
}

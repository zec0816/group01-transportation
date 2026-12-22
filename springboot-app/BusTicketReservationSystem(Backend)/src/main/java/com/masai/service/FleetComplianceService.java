package com.masai.service;

import java.time.LocalDate;
import java.util.List;

import com.masai.dto.BusDocumentsRequest;
import com.masai.dto.ComplianceReport;
import com.masai.dto.FleetAlert;
import com.masai.dto.MaintenanceCompletion;
import com.masai.dto.MaintenanceRequest;
import com.masai.dto.MaintenanceResponse;
import com.masai.exception.BusException;
import com.masai.exception.DriverException;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.model.Driver;
import com.masai.model.MaintenanceRecord;

/**
 * Module 2 - PROVIDED interface: maintenance, road tax and permit expiry tracking
 * that blocks buses which are due, and licence checks for drivers.
 */
public interface FleetComplianceService {

	/** Reasons why the bus may not operate on the date; empty list = allowed. No access check. */
	List<String> busIssues(Bus bus, LocalDate date);

	/** Reasons why the driver may not drive on the date; empty list = allowed. No access check. */
	List<String> driverIssues(Driver driver, LocalDate date);

	ComplianceReport checkBus(Integer busId, LocalDate date, String key) throws BusException, UserException;

	ComplianceReport checkDriver(Integer driverId, LocalDate date, String key) throws DriverException, UserException;

	Bus updateDocuments(Integer busId, BusDocumentsRequest request, String key) throws BusException, UserException;

	MaintenanceResponse startMaintenance(MaintenanceRequest request, String key)
			throws BusException, SchedulingException, UserException;

	MaintenanceRecord completeMaintenance(Integer recordId, MaintenanceCompletion completion, String key)
			throws SchedulingException, UserException;

	List<MaintenanceRecord> maintenanceHistory(Integer busId, String key) throws BusException, UserException;

	/** Expired / soon-expiring road tax, permits, services and driver licences. */
	List<FleetAlert> alerts(Integer withinDays, String key) throws UserException;
}

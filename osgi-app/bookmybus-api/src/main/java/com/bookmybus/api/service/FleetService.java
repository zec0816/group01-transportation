package com.bookmybus.api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.bookmybus.api.dto.BusDTO;
import com.bookmybus.api.dto.ComplianceDTO;
import com.bookmybus.api.dto.ComplianceReport;
import com.bookmybus.api.dto.DriverDTO;
import com.bookmybus.api.dto.FleetAlert;
import com.bookmybus.api.dto.GenerationResult;
import com.bookmybus.api.dto.MaintenanceDTO;
import com.bookmybus.api.dto.MaintenanceResult;
import com.bookmybus.api.dto.RouteDTO;
import com.bookmybus.api.dto.SeatMap;
import com.bookmybus.api.dto.StopDTO;
import com.bookmybus.api.dto.TimetableRequest;
import com.bookmybus.api.dto.TripAtRisk;
import com.bookmybus.api.dto.TripDisruption;
import com.bookmybus.api.dto.TripRequest;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.exception.ScheduleConflictException;
import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.BusType;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.LayoutType;
import com.bookmybus.api.model.MaintenanceRecord;
import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.RouteStop;
import com.bookmybus.api.model.SeatLayout;
import com.bookmybus.api.model.Timetable;
import com.bookmybus.api.model.Trip;
import com.bookmybus.api.model.TripStatus;

/**
 * Module 2 - Route, Fleet & Trip Scheduling (owner: Tan Zec Vone).
 *
 * Provided by FleetServiceImpl in bundle bookmybus-fleet and registered in the OSGi
 * service registry under this interface. Other modules use it to find trips
 * (Module 3), price them by distance and seat class (Module 4) and read drivers
 * and trips (Module 5).
 */
public interface FleetService {

	// ---------------- routes and stops ----------------

	/** Creates a route when routeId is null, otherwise updates it. */
	Route saveRoute(RouteDTO dto) throws FleetException;

	/** Refused while trips or timetables use the route. */
	void deleteRoute(Long routeId) throws FleetException;

	Route getRoute(Long routeId) throws FleetException;

	List<Route> listRoutes() throws FleetException;

	/** Adds an intermediate stop; distances and times must grow along the route. */
	RouteStop addStop(Long routeId, StopDTO dto) throws FleetException;

	void removeStop(Long routeId, Long stopId) throws FleetException;

	// ---------------- seat layouts ----------------

	/** A new template, e.g. VIP_2_1 with 9 rows = 27 seats. */
	SeatLayout createSeatLayout(LayoutType type, String name, int rows, int backRowSeats) throws FleetException;

	List<SeatLayout> listSeatLayouts() throws FleetException;

	/** Refused while buses use the layout. */
	void deleteSeatLayout(Long layoutId) throws FleetException;

	SeatMap getSeatMap(Long layoutId) throws FleetException;

	// ---------------- buses ----------------

	/** Creates a bus when busId is null, otherwise updates it. Seats come from the seat layout. */
	Bus saveBus(BusDTO dto) throws FleetException;

	/** Refused while the bus has trips or timetables; retire it instead. */
	void deleteBus(Long busId) throws FleetException;

	Bus getBus(Long busId) throws FleetException;

	List<Bus> listBuses() throws FleetException;

	List<Bus> getBusesByType(BusType type) throws FleetException;

	/** Active buses with valid documents, not in maintenance and free between the two times. */
	List<Bus> getAvailableBuses(LocalDateTime from, LocalDateTime to) throws FleetException;

	// ---------------- drivers ----------------

	/** Creates a driver when driverId is null, otherwise updates it. */
	Driver saveDriver(DriverDTO dto) throws FleetException;

	/** Refused while the driver has trips or timetables; set INACTIVE instead. */
	void deleteDriver(Long driverId) throws FleetException;

	Driver getDriver(Long driverId) throws FleetException;

	List<Driver> listDrivers() throws FleetException;

	/** Active drivers with a valid licence who are free between the two times. */
	List<Driver> getAvailableDrivers(LocalDateTime from, LocalDateTime to) throws FleetException;

	/** The driver's trips (not cancelled) departing between the two dates, inclusive. */
	List<Trip> getDriverSchedule(Long driverId, LocalDate from, LocalDate to) throws FleetException;

	// ---------------- trips ----------------

	/**
	 * Schedules one trip after checking the bus and driver: no time clash (with a
	 * turnaround buffer), valid road tax / permit / licence, not in maintenance.
	 */
	Trip scheduleTrip(TripRequest request) throws FleetException, ScheduleConflictException;

	Trip getTrip(Long tripId) throws FleetException;

	/** All trips, optionally filtered; any filter may be null. */
	List<Trip> listTrips(LocalDate date, Long routeId, TripStatus status) throws FleetException;

	/** Upcoming trips on a date whose route serves from -> to, including intermediate stops. */
	List<Trip> searchTrips(String from, String to, LocalDate date) throws FleetException;

	/** Moves an upcoming trip to another bus and/or driver (null keeps the current one). */
	Trip assignBusAndDriver(Long tripId, Long busId, Long driverId) throws FleetException, ScheduleConflictException;

	/** Shifts the trip's times and notifies its passengers through Module 5. */
	TripDisruption delayTrip(Long tripId, int minutes, String reason) throws FleetException;

	/** Cancels the trip and notifies its passengers through Module 5. */
	TripDisruption cancelTrip(Long tripId, String reason) throws FleetException;

	Trip markDeparted(Long tripId) throws FleetException;

	Trip markCompleted(Long tripId) throws FleetException;

	/** The seat map of the bus running the trip (Module 3 overlays bookings on it). */
	SeatMap getTripSeatMap(Long tripId) throws FleetException;

	/** Upcoming trips in the next days whose bus or driver can no longer run them. */
	List<TripAtRisk> getTripsAtRisk(int days) throws FleetException;

	// ---------------- timetables ----------------

	Timetable saveTimetable(TimetableRequest request) throws FleetException;

	List<Timetable> listTimetables() throws FleetException;

	Timetable getTimetable(Long timetableId) throws FleetException;

	/** Stops a timetable from generating more trips; trips already made are kept. */
	void deactivateTimetable(Long timetableId) throws FleetException;

	/** Refused once the timetable has generated trips; deactivate it instead. */
	void deleteTimetable(Long timetableId) throws FleetException;

	/**
	 * Turns a timetable into dated trips between the two dates (null = sensible
	 * defaults). Dates that cannot run are skipped and reported with the reasons.
	 */
	GenerationResult generateTimetable(Long timetableId, LocalDate from, LocalDate to) throws FleetException;

	// ---------------- compliance and maintenance ----------------

	/** Records new road tax, permit or service dates for a bus. */
	Bus recordCompliance(Long busId, ComplianceDTO dto) throws FleetException;

	ComplianceReport checkBus(Long busId, LocalDate date) throws FleetException;

	ComplianceReport checkDriver(Long driverId, LocalDate date) throws FleetException;

	/** Sends a bus to the workshop and lists the upcoming trips that lost their bus. */
	MaintenanceResult startMaintenance(MaintenanceDTO dto) throws FleetException;

	/** Closes a workshop record; a ROUTINE_SERVICE also sets the next service due date. */
	MaintenanceRecord completeMaintenance(Long recordId, LocalDate completedDate, BigDecimal cost,
			LocalDate nextServiceDue) throws FleetException;

	List<MaintenanceRecord> getMaintenanceHistory(Long busId) throws FleetException;

	/** Road tax, permits, services and licences that expired or fall due within the window. */
	List<FleetAlert> flagExpiringDocuments(int withinDays) throws FleetException;
}

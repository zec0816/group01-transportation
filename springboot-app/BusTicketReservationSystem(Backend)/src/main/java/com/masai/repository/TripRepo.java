package com.masai.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.masai.model.Trip;
import com.masai.model.TripStatus;

/** Module 2 */
public interface TripRepo extends JpaRepository<Trip, Integer> {

	/**
	 * Non-cancelled trips of a bus whose time window overlaps [start, end).
	 * Two intervals overlap when each one starts before the other one ends.
	 * excludeTripId lets a trip being reassigned ignore itself (pass -1 for none).
	 */
	@Query("select t from Trip t where t.bus.busId = :busId and t.status <> com.masai.model.TripStatus.CANCELLED"
			+ " and t.tripId <> :excludeTripId and t.departureTime < :end and t.arrivalTime > :start"
			+ " order by t.departureTime")
	List<Trip> findBusClashes(@Param("busId") Integer busId, @Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end, @Param("excludeTripId") Integer excludeTripId);

	/** Same as {@link #findBusClashes} but for a driver. */
	@Query("select t from Trip t where t.driver.driverId = :driverId and t.status <> com.masai.model.TripStatus.CANCELLED"
			+ " and t.tripId <> :excludeTripId and t.departureTime < :end and t.arrivalTime > :start"
			+ " order by t.departureTime")
	List<Trip> findDriverClashes(@Param("driverId") Integer driverId, @Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end, @Param("excludeTripId") Integer excludeTripId);

	boolean existsByTimetable_TimetableIdAndServiceDate(Integer timetableId, LocalDate serviceDate);

	List<Trip> findByServiceDateAndStatusInOrderByDepartureTime(LocalDate serviceDate, Collection<TripStatus> statuses);

	List<Trip> findByStatusInAndDepartureTimeBetweenOrderByDepartureTime(Collection<TripStatus> statuses,
			LocalDateTime from, LocalDateTime to);

	List<Trip> findByBus_BusIdAndStatusInAndDepartureTimeAfterOrderByDepartureTime(Integer busId,
			Collection<TripStatus> statuses, LocalDateTime after);

	List<Trip> findByDriver_DriverIdAndDepartureTimeBetweenOrderByDepartureTime(Integer driverId,
			LocalDateTime from, LocalDateTime to);

	List<Trip> findAllByOrderByDepartureTimeDesc();

	boolean existsByTimetable_TimetableId(Integer timetableId);

	boolean existsByRoute_RouteId(Integer routeId);

	boolean existsByBus_BusId(Integer busId);

	boolean existsByDriver_DriverId(Integer driverId);
}

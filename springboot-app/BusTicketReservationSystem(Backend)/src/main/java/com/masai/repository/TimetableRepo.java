package com.masai.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.masai.model.Timetable;

/** Module 2 */
public interface TimetableRepo extends JpaRepository<Timetable, Integer> {

	List<Timetable> findByRoute_RouteId(Integer routeId);

	boolean existsByRoute_RouteIdAndActiveTrue(Integer routeId);

	boolean existsByBus_BusIdAndActiveTrue(Integer busId);

	boolean existsByDriver_DriverIdAndActiveTrue(Integer driverId);

	boolean existsByRoute_RouteId(Integer routeId);

	boolean existsByBus_BusId(Integer busId);

	boolean existsByDriver_DriverId(Integer driverId);
}

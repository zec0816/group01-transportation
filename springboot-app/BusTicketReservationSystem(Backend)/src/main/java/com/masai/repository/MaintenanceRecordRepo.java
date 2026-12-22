package com.masai.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.masai.model.MaintenanceRecord;

/** Module 2 */
public interface MaintenanceRecordRepo extends JpaRepository<MaintenanceRecord, Integer> {

	List<MaintenanceRecord> findByBus_BusIdOrderByStartDateDesc(Integer busId);

	/** Records still open (bus still in the workshop). */
	List<MaintenanceRecord> findByBus_BusIdAndCompletedDateIsNull(Integer busId);

	void deleteByBus_BusId(Integer busId);
}

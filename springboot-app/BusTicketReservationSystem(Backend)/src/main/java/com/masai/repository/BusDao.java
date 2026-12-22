package com.masai.repository;


import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.masai.model.Bus;

//JPA Repository is mainly used for managing the data in a Spring Boot Application.
@Repository
public interface BusDao extends JpaRepository<Bus, Integer> {
	
//	this method is created to find bus by type
	
	public List<Bus> findByBusType(String busType);

	// Module 2: plate number is unique per vehicle
	public Optional<Bus> findByPlateNumber(String plateNumber);

	// Module 2: buses using a seat layout template
	public boolean existsBySeatLayout_LayoutId(Integer layoutId);

}

package com.masai.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.masai.model.Driver;
import com.masai.model.DriverStatus;

/** Module 2 */
public interface DriverRepo extends JpaRepository<Driver, Integer> {

	Optional<Driver> findByLicenceNumberIgnoreCase(String licenceNumber);

	List<Driver> findByStatus(DriverStatus status);
}

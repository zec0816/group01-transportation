package com.masai.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.masai.model.SeatLayout;

/** Module 2 */
public interface SeatLayoutRepo extends JpaRepository<SeatLayout, Integer> {

	Optional<SeatLayout> findByNameIgnoreCase(String name);
}

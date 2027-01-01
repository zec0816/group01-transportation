package com.masai.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.masai.model.Feedback;

/** Module 5 (modified) - reviews. */
public interface FeedbackDao extends JpaRepository<Feedback, Integer> {

	boolean existsByUserIdAndTrip_TripId(Integer userId, Integer tripId);

	List<Feedback> findByUserIdOrderByCreatedAtDescFeedbackIdDesc(Integer userId);

	List<Feedback> findAllByOrderByCreatedAtDescFeedbackIdDesc();

	long countByDriver_DriverIdAndCreatedAtGreaterThanEqual(Integer driverId, LocalDateTime since);

	/** Null when the driver has no reviews. */
	@Query("select avg(f.driverRating) from Feedback f where f.driver.driverId = :driverId and f.createdAt >= :since")
	Double averageDriverRating(@Param("driverId") Integer driverId, @Param("since") LocalDateTime since);
}

package com.masai.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.masai.model.Notification;

/** Module 5 */
public interface NotificationRepo extends JpaRepository<Notification, Integer> {

	List<Notification> findByUserIdOrderByCreatedAtDescNotificationIdDesc(Integer userId);

	List<Notification> findByUserIdAndReadAtIsNullOrderByCreatedAtDescNotificationIdDesc(Integer userId);

	boolean existsByUserIdAndReminderTripId(Integer userId, Integer reminderTripId);
}

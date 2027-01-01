package com.masai.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Module 5 - a message in a passenger's notification centre. */
@Entity
@Table(name = "notification", uniqueConstraints = @UniqueConstraint(columnNames = { "user_id", "reminder_trip_id" }))
@Getter
@Setter
@NoArgsConstructor
public class Notification {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer notificationId;

	@JsonIgnore
	@Column(name = "user_id", nullable = false)
	private Integer userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "notification_type", nullable = false)
	private NotificationType type;

	@Column(length = 1000, nullable = false)
	private String message;

	/** Set only on trip reminders; with the unique key it stops a second reminder for the same trip. */
	@JsonIgnore
	@Column(name = "reminder_trip_id")
	private Integer reminderTripId;

	private LocalDateTime createdAt;

	/** Null while unread. */
	private LocalDateTime readAt;

	public Notification(Integer userId, NotificationType type, String message, Integer reminderTripId,
			LocalDateTime createdAt) {
		this.userId = userId;
		this.type = type;
		this.message = message;
		this.reminderTripId = reminderTripId;
		this.createdAt = createdAt;
	}
}

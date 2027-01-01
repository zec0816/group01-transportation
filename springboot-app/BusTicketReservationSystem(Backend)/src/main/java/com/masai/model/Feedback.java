package com.masai.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Module 5 (modified) - one passenger's review of one trip.
 *
 * In the base app a review pointed at a bus, one-to-one, so a bus could be reviewed only once and
 * often the wrong bus was recorded. A review now belongs to a dated trip, and the driver is copied
 * from the trip when it is written, so the score stays with the person who actually drove.
 * The table has a new name because the old one keeps its one-to-one unique keys.
 */
@Entity
@Table(name = "trip_feedback", uniqueConstraints = @UniqueConstraint(columnNames = { "user_id", "trip_id" }))
@Getter
@Setter
@NoArgsConstructor
public class Feedback {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer feedbackId;

	@Column(name = "user_id", nullable = false)
	private Integer userId;

	private String passengerName;

	@ManyToOne(optional = false)
	@JoinColumn(name = "trip_id")
	private Trip trip;

	@ManyToOne(optional = false)
	private Driver driver;

	private int driverRating;

	private int serviceRating;

	private int overallRating;

	@Column(length = 1000)
	private String comments;

	private LocalDateTime createdAt;

	/** Null until the author edits the review. */
	private LocalDateTime updatedAt;

	@Column(length = 1000)
	private String reply;

	private LocalDateTime repliedAt;

	@Override
	public String toString() {
		return "Feedback [feedbackId=" + feedbackId + ", userId=" + userId + ", overallRating=" + overallRating + "]";
	}
}

package com.masai.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Module 5 - a passenger's complaint and its progress. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class ComplaintTicket {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer ticketId;

	@Column(nullable = false)
	private Integer userId;

	private String passengerName;

	/** Null when the complaint is not about one trip. */
	@ManyToOne
	private Trip trip;

	@Enumerated(EnumType.STRING)
	private ComplaintCategory category;

	@Column(length = 150)
	private String subject;

	@Column(length = 1000)
	private String description;

	@Enumerated(EnumType.STRING)
	private ComplaintStatus status = ComplaintStatus.OPEN;

	@Column(length = 1000)
	private String staffNote;

	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;
}

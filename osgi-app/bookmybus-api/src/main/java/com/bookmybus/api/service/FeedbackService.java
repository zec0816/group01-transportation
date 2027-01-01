package com.bookmybus.api.service;

import java.time.LocalDate;
import java.util.List;

import com.bookmybus.api.dto.ComplaintRequest;
import com.bookmybus.api.dto.DriverScore;
import com.bookmybus.api.dto.FeedbackRequest;
import com.bookmybus.api.dto.OperationsDashboard;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ComplaintStatus;
import com.bookmybus.api.model.ComplaintTicket;
import com.bookmybus.api.model.Feedback;
import com.bookmybus.api.model.Notification;
import com.bookmybus.api.model.NotificationType;
import com.bookmybus.api.model.ReportFormat;

/**
 * Module 5 - Feedback, Notifications & Operations Analytics (owner: Aqmal Iman Bin Asmadi Yusri).
 *
 * Provided by FeedbackServiceImpl in bundle bookmybus-feedback. Other modules only need
 * {@link #notify}: Module 2 calls it when a trip is delayed or cancelled, and Module 3 can call it
 * when a booking is confirmed. Module 2 binds to this service as an optional, dynamic reference.
 */
public interface FeedbackService {

	// ---------------- notification centre (UC-29) ----------------

	/** Puts a message in the user's notification centre. Delivery is simulated in the log. */
	void notify(Long userId, NotificationType type, String msg);

	/** The user's notifications, newest first. */
	List<Notification> listNotifications(Long userId, boolean unreadOnly) throws FeedbackException;

	/** Marks one of the user's notifications as read, or all of them when notificationId is null. */
	int markRead(Long userId, Long notificationId) throws FeedbackException;

	/** Reminds the passengers of trips departing soon, once per trip. Also runs on a schedule. */
	int sendDueReminders() throws FeedbackException;

	// ---------------- feedback (UC-25, UC-27) ----------------

	/** Saves a review. The user must have boarded the trip and may review it once. */
	Feedback submitFeedback(Long userId, Long tripId, FeedbackRequest request) throws FeedbackException;

	/** Only the author may edit a review. */
	Feedback editFeedback(Long feedbackId, Long userId, FeedbackRequest request) throws FeedbackException;

	/** All reviews, newest first, optionally filtered; any filter may be null. */
	List<Feedback> listFeedback(Long userId, Long tripId, Long driverId, boolean unansweredOnly)
			throws FeedbackException;

	/** Saves the operator's reply and notifies the author. */
	Feedback replyToFeedback(Long feedbackId, String reply) throws FeedbackException;

	// ---------------- driver performance (UC-26) ----------------

	DriverScore getDriverScore(Long driverId) throws FeedbackException;

	/** Every driver, best score first; drivers without a score come last. */
	List<DriverScore> rankDrivers() throws FeedbackException;

	// ---------------- complaint tickets (UC-28) ----------------

	ComplaintTicket lodgeComplaint(ComplaintRequest request) throws FeedbackException;

	ComplaintTicket getComplaint(Long ticketId) throws FeedbackException;

	/** Newest first, optionally filtered; any filter may be null. */
	List<ComplaintTicket> listComplaints(Long userId, ComplaintStatus status) throws FeedbackException;

	/** Moves a ticket along its workflow and notifies the passenger. Resolving needs a note. */
	ComplaintTicket updateComplaint(Long ticketId, ComplaintStatus status, String note) throws FeedbackException;

	// ---------------- operations dashboard (UC-30) ----------------

	OperationsDashboard getDashboard(LocalDate from, LocalDate to) throws FeedbackException;

	/** The dashboard as a file. */
	byte[] exportReport(LocalDate from, LocalDate to, ReportFormat format) throws FeedbackException;
}

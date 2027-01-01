package com.masai.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.dto.ComplaintRequest;
import com.masai.dto.ComplaintUpdateRequest;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.ComplaintStatus;
import com.masai.model.ComplaintTicket;
import com.masai.model.CurrentUserSession;
import com.masai.model.NotificationType;
import com.masai.model.User;
import com.masai.repository.ComplaintRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional(rollbackFor = Exception.class)
public class ComplaintServiceImpl implements ComplaintService {

	private final ComplaintRepo complaintRepo;
	private final TripRepo tripRepo;
	private final NotificationService notificationService;
	private final PassengerGuard passengerGuard;
	private final AccessGuard accessGuard;
	private final Clock clock;

	public ComplaintServiceImpl(ComplaintRepo complaintRepo, TripRepo tripRepo,
			NotificationService notificationService, PassengerGuard passengerGuard, AccessGuard accessGuard,
			Clock clock) {
		this.complaintRepo = complaintRepo;
		this.tripRepo = tripRepo;
		this.notificationService = notificationService;
		this.passengerGuard = passengerGuard;
		this.accessGuard = accessGuard;
		this.clock = clock;
	}

	@Override
	public ComplaintTicket lodge(ComplaintRequest request, String key) throws FeedbackException, UserException {
		User passenger = passengerGuard.requirePassenger(key, "lodge a complaint");
		ComplaintTicket ticket = new ComplaintTicket();
		if (request.tripId() != null) {
			ticket.setTrip(tripRepo.findById(request.tripId()).orElseThrow(
					() -> new FeedbackException("Trip with id " + request.tripId() + " does not exist")));
		}
		ticket.setUserId(passenger.getUserLoginId());
		ticket.setPassengerName(PassengerGuard.fullName(passenger));
		ticket.setCategory(request.category());
		ticket.setSubject(request.subject().trim());
		ticket.setDescription(request.description().trim());
		ticket.setStatus(ComplaintStatus.OPEN);
		ticket.setCreatedAt(now());
		ticket.setUpdatedAt(ticket.getCreatedAt());
		return complaintRepo.save(ticket);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ComplaintTicket> myComplaints(String key) throws UserException {
		return complaintRepo.findByUserIdOrderByCreatedAtDescTicketIdDesc(
				passengerGuard.requirePassenger(key, "view complaints").getUserLoginId());
	}

	@Override
	@Transactional(readOnly = true)
	public ComplaintTicket viewComplaint(Integer ticketId, String key) throws FeedbackException, UserException {
		CurrentUserSession session = accessGuard.requireLogin(key, "view complaints");
		ComplaintTicket ticket = findTicket(ticketId);
		if (!PassengerGuard.isStaff(session) && !ticket.getUserId().equals(session.getUserId())) {
			throw new FeedbackException("Complaint with id " + ticketId + " does not exist");
		}
		return ticket;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ComplaintTicket> viewComplaints(ComplaintStatus status, String key) throws UserException {
		accessGuard.requireStaff(key, "view all complaints");
		return status == null ? complaintRepo.findAllByOrderByCreatedAtDescTicketIdDesc()
				: complaintRepo.findByStatusOrderByCreatedAtDescTicketIdDesc(status);
	}

	@Override
	public ComplaintTicket updateStatus(Integer ticketId, ComplaintUpdateRequest request, String key)
			throws FeedbackException, UserException {
		accessGuard.requireStaff(key, "update complaints");
		ComplaintTicket ticket = findTicket(ticketId);
		if (!ticket.getStatus().canMoveTo(request.status())) {
			throw new FeedbackException("Complaint " + ticketId + " is " + ticket.getStatus() + " and cannot become "
					+ request.status());
		}
		String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
		if (request.status() == ComplaintStatus.RESOLVED && note == null) {
			throw new FeedbackException(
					"A note is required when resolving a complaint, so the passenger knows the outcome");
		}
		ticket.setStatus(request.status());
		if (note != null) {
			ticket.setStaffNote(note);
		}
		ticket.setUpdatedAt(now());
		ComplaintTicket saved = complaintRepo.save(ticket);
		notificationService.send(saved.getUserId(), NotificationType.COMPLAINT_UPDATE,
				"Your complaint #" + ticketId + " (" + saved.getSubject() + ") is now "
						+ saved.getStatus().name().replace('_', ' ') + (note == null ? "." : ": " + note));
		return saved;
	}

	private ComplaintTicket findTicket(Integer ticketId) throws FeedbackException {
		return complaintRepo.findById(ticketId)
				.orElseThrow(() -> new FeedbackException("Complaint with id " + ticketId + " does not exist"));
	}

	private LocalDateTime now() {
		return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
	}
}

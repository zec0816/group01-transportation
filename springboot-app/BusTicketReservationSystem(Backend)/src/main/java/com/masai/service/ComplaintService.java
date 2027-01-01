package com.masai.service;

import java.util.List;

import com.masai.dto.ComplaintRequest;
import com.masai.dto.ComplaintUpdateRequest;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.ComplaintStatus;
import com.masai.model.ComplaintTicket;

/** Module 5 - PROVIDED interface: complaint tickets (UC-28). */
public interface ComplaintService {

	ComplaintTicket lodge(ComplaintRequest request, String key) throws FeedbackException, UserException;

	List<ComplaintTicket> myComplaints(String key) throws UserException;

	/** The passenger who lodged it, or staff. */
	ComplaintTicket viewComplaint(Integer ticketId, String key) throws FeedbackException, UserException;

	/** Staff listing, newest first; status may be null. */
	List<ComplaintTicket> viewComplaints(ComplaintStatus status, String key) throws UserException;

	/** Moves a ticket along its workflow and notifies the passenger. Resolving needs a note. */
	ComplaintTicket updateStatus(Integer ticketId, ComplaintUpdateRequest request, String key)
			throws FeedbackException, UserException;
}

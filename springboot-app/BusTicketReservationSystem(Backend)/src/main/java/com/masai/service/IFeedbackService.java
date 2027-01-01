package com.masai.service;

import java.util.List;

import com.masai.dto.FeedbackRequest;
import com.masai.dto.FeedbackUpdateRequest;
import com.masai.dto.ReviewableTrip;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Feedback;

/** Module 5 (modified) - PROVIDED interface: trip reviews and operator replies (UC-25, UC-27). */
public interface IFeedbackService {

	/** Trips the passenger boarded and has not reviewed yet. */
	List<ReviewableTrip> reviewableTrips(String key) throws UserException;

	/** The passenger must have boarded the trip and may review it once. */
	Feedback addFeedback(FeedbackRequest request, String key) throws FeedbackException, UserException;

	/** Only the author may edit a review. */
	Feedback updateFeedback(Integer feedbackId, FeedbackUpdateRequest request, String key)
			throws FeedbackException, UserException;

	List<Feedback> myFeedback(String key) throws UserException;

	/** Staff listing, newest first, with optional filters. */
	List<Feedback> viewAllFeedback(Integer tripId, Integer driverId, boolean unansweredOnly, String key)
			throws UserException;

	/** Saves the operator's reply and notifies the author. */
	Feedback replyToFeedback(Integer feedbackId, String reply, String key) throws FeedbackException, UserException;
}

package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.FeedbackRequest;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.Feedback;

@Service
@Command(scope = "feedback", name = "submit", description = "Review a trip you boarded, e.g. feedback:submit 7 1 9 8 9 \"Smooth ride\"")
public class SubmitCommand extends FeedbackCommand {

	@Argument(index = 0, name = "userId", required = true)
	Long userId;

	@Argument(index = 1, name = "tripId", required = true)
	Long tripId;

	@Argument(index = 2, name = "driverRating", required = true, description = "1 to 10")
	Integer driverRating;

	@Argument(index = 3, name = "serviceRating", required = true, description = "1 to 10")
	Integer serviceRating;

	@Argument(index = 4, name = "overallRating", required = true, description = "1 to 10")
	Integer overallRating;

	@Argument(index = 5, name = "comments", required = false)
	String comments;

	@Override
	protected void run() throws FeedbackException {
		Feedback saved = feedback.submitFeedback(userId, tripId,
				new FeedbackRequest(driverRating, serviceRating, overallRating, comments));
		ok("Review #" + saved.feedbackId() + " saved");
		printFeedback(List.of(saved));
	}
}

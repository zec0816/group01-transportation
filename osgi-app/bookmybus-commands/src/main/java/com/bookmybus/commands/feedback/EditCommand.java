package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.FeedbackRequest;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.Feedback;

@Service
@Command(scope = "feedback", name = "edit", description = "Edit your own review; only the options you give are changed")
public class EditCommand extends FeedbackCommand {

	@Option(name = "--driver", description = "1 to 10")
	Integer driverRating;

	@Option(name = "--service", description = "1 to 10")
	Integer serviceRating;

	@Option(name = "--overall", description = "1 to 10")
	Integer overallRating;

	@Option(name = "--comments", description = "New comments")
	String comments;

	@Argument(index = 0, name = "feedbackId", required = true)
	Long feedbackId;

	@Argument(index = 1, name = "userId", required = true)
	Long userId;

	@Override
	protected void run() throws FeedbackException {
		Feedback saved = feedback.editFeedback(feedbackId, userId,
				new FeedbackRequest(driverRating, serviceRating, overallRating, comments));
		ok("Review #" + feedbackId + " updated");
		printFeedback(List.of(saved));
	}
}

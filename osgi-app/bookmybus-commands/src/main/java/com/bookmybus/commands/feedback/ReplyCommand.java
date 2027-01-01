package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;

@Service
@Command(scope = "feedback", name = "reply", description = "Reply to a review as the operator; the author is notified")
public class ReplyCommand extends FeedbackCommand {

	@Argument(index = 0, name = "feedbackId", required = true)
	Long feedbackId;

	@Argument(index = 1, name = "reply", required = true)
	String reply;

	@Override
	protected void run() throws FeedbackException {
		printFeedback(List.of(feedback.replyToFeedback(feedbackId, reply)));
	}
}

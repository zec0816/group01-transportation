package com.bookmybus.commands.feedback;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;

@Service
@Command(scope = "feedback", name = "list", description = "List reviews, newest first")
public class ListCommand extends FeedbackCommand {

	@Option(name = "--user", description = "Only reviews by this user")
	Long userId;

	@Option(name = "--trip", description = "Only reviews of this trip")
	Long tripId;

	@Option(name = "--driver", description = "Only reviews of this driver")
	Long driverId;

	@Option(name = "--unanswered", description = "Only reviews without an operator reply")
	boolean unanswered;

	@Override
	protected void run() throws FeedbackException {
		printFeedback(feedback.listFeedback(userId, tripId, driverId, unanswered));
	}
}

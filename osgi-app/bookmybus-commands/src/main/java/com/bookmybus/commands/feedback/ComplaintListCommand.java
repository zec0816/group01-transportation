package com.bookmybus.commands.feedback;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ComplaintStatus;

@Service
@Command(scope = "feedback", name = "complaint-list", description = "List complaints, newest first")
public class ComplaintListCommand extends FeedbackCommand {

	@Option(name = "--user", description = "Only complaints by this user")
	Long userId;

	@Option(name = "--status", description = "OPEN, IN_PROGRESS, RESOLVED or CLOSED")
	String status;

	@Override
	protected void run() throws FeedbackException {
		printComplaints(feedback.listComplaints(userId, choice(ComplaintStatus.class, status)));
	}
}

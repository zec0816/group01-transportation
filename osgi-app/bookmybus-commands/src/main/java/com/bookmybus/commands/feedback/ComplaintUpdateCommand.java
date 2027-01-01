package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ComplaintStatus;
import com.bookmybus.api.model.ComplaintTicket;

@Service
@Command(scope = "feedback", name = "complaint-update", description = "Move a complaint to its next status; the passenger is notified")
public class ComplaintUpdateCommand extends FeedbackCommand {

	@Argument(index = 0, name = "ticketId", required = true)
	Long ticketId;

	@Argument(index = 1, name = "status", required = true, description = "IN_PROGRESS, RESOLVED or CLOSED")
	String status;

	@Argument(index = 2, name = "note", required = false, description = "Required when resolving")
	String note;

	@Override
	protected void run() throws FeedbackException {
		ComplaintTicket ticket = feedback.updateComplaint(ticketId, choice(ComplaintStatus.class, status), note);
		ok("Complaint #" + ticketId + " is now " + ticket.status());
		printComplaints(List.of(ticket));
	}
}

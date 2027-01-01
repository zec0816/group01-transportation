package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ComplaintTicket;

@Service
@Command(scope = "feedback", name = "complaint-show", description = "Track one complaint")
public class ComplaintShowCommand extends FeedbackCommand {

	@Argument(index = 0, name = "ticketId", required = true)
	Long ticketId;

	@Override
	protected void run() throws FeedbackException {
		ComplaintTicket ticket = feedback.getComplaint(ticketId);
		printComplaints(List.of(ticket));
		out.println("Lodged " + dateTime(ticket.createdAt()) + ": " + ticket.description());
	}
}

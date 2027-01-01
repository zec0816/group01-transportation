package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.ComplaintRequest;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ComplaintCategory;
import com.bookmybus.api.model.ComplaintTicket;

@Service
@Command(scope = "feedback", name = "complaint-lodge", description = "Lodge a complaint, e.g. feedback:complaint-lodge --trip 1 7 DELAY \"Late bus\" \"Left 45 min late\"")
public class ComplaintLodgeCommand extends FeedbackCommand {

	@Option(name = "--trip", description = "The trip it is about, if any")
	Long tripId;

	@Argument(index = 0, name = "userId", required = true)
	Long userId;

	@Argument(index = 1, name = "category", required = true, description = "DRIVER, BUS_CONDITION, DELAY, REFUND or OTHER")
	String category;

	@Argument(index = 2, name = "subject", required = true)
	String subject;

	@Argument(index = 3, name = "description", required = true)
	String description;

	@Override
	protected void run() throws FeedbackException {
		ComplaintTicket ticket = feedback.lodgeComplaint(new ComplaintRequest(userId, tripId,
				choice(ComplaintCategory.class, category), subject, description));
		ok("Complaint #" + ticket.ticketId() + " lodged");
		printComplaints(List.of(ticket));
	}
}

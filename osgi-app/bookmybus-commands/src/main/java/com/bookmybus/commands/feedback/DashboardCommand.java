package com.bookmybus.commands.feedback;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.dto.OperationsDashboard;
import com.bookmybus.api.dto.RouteLoad;
import com.bookmybus.api.exception.FeedbackException;

@Service
@Command(scope = "feedback", name = "dashboard", description = "Show seats filled, revenue, cancellation rate and ratings for a period")
public class DashboardCommand extends FeedbackCommand {

	@Option(name = "--from", description = "First service date (default: 30 days ago)")
	String from = "-30";

	@Option(name = "--to", description = "Last service date (default: today)")
	String to = "today";

	@Override
	protected void run() throws FeedbackException {
		OperationsDashboard d = feedback.getDashboard(date(from), date(to));
		out.println("Operations dashboard, " + d.from() + " to " + d.to());
		ShellTable figures = table("Measure", "Value");
		figures.addRow().addContent("Trips", d.trips());
		figures.addRow().addContent("Trips cancelled", d.cancelledTrips() + " (" + one(d.cancellationRatePercent(), "%)"));
		figures.addRow().addContent("Trips delayed", d.delayedTrips());
		figures.addRow().addContent("Seats filled",
				d.seatsSold() + " of " + d.seatsOffered() + " (" + one(d.seatsFilledPercent(), "%)"));
		figures.addRow().addContent("Net revenue", d.payments() == null ? "not available (Module 4 is not installed)"
				: "RM " + d.payments().net().toPlainString());
		figures.addRow().addContent("Average overall rating", one(d.averageRating(), "/10") + " from " + d.reviews() + " review(s)");
		figures.addRow().addContent("Unresolved complaints now", d.unresolvedComplaints());
		figures.print(out);
		ShellTable routes = table("Route", "Trips", "Seats sold", "Seats offered", "Filled");
		for (RouteLoad r : d.routes()) {
			routes.addRow().addContent(r.route(), r.trips(), r.seatsSold(), r.seatsOffered(), one(r.filledPercent(), "%"));
		}
		routes.print(out);
	}
}

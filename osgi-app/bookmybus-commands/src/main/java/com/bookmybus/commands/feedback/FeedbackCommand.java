package com.bookmybus.commands.feedback;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.apache.karaf.shell.api.action.Action;
import org.apache.karaf.shell.api.action.lifecycle.Reference;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.dto.DriverScore;
import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ComplaintTicket;
import com.bookmybus.api.model.Feedback;
import com.bookmybus.api.service.FeedbackService;

/**
 * Base of every Module 5 shell command. Karaf injects {@link FeedbackService} from the OSGi service
 * registry; the command only turns text into calls and prints the result.
 */
public abstract class FeedbackCommand implements Action {

	private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");
	private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");
	private static final String RED = "\u001B[31m";
	private static final String GREEN = "\u001B[32m";
	private static final String RESET = "\u001B[0m";

	@Reference
	protected FeedbackService feedback;

	protected final PrintStream out = System.out;

	@Override
	public Object execute() {
		try {
			run();
		} catch (FeedbackException | IllegalArgumentException e) {
			out.println(RED + "Error: " + e.getMessage() + RESET);
		}
		return null;
	}

	protected abstract void run() throws FeedbackException;

	// ---------------- reading input ----------------

	/** 2027-01-05, today, tomorrow or +3 / -30 (days from today). */
	static LocalDate date(String text) {
		String t = text.trim().toLowerCase(Locale.ROOT);
		LocalDate today = LocalDate.now(MALAYSIA);
		if (t.equals("today")) {
			return today;
		}
		if (t.equals("tomorrow")) {
			return today.plusDays(1);
		}
		if (t.matches("[+-]\\d{1,5}")) {
			return today.plusDays(Long.parseLong(t));
		}
		try {
			return LocalDate.parse(t);
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("'" + text + "' is not a date; use yyyy-MM-dd, today, tomorrow or +N");
		}
	}

	/** Null stays null, so an option that was not typed means "no filter". */
	static <E extends Enum<E>> E choice(Class<E> type, String text) {
		if (text == null) {
			return null;
		}
		String t = text.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
		for (E value : type.getEnumConstants()) {
			if (value.name().equals(t)) {
				return value;
			}
		}
		throw new IllegalArgumentException("'" + text + "' is not one of " + Arrays.toString(type.getEnumConstants()));
	}

	// ---------------- printing results ----------------

	protected void ok(String message) {
		out.println(GREEN + message + RESET);
	}

	static String text(Object value) {
		return value == null ? "-" : value.toString();
	}

	static String dateTime(LocalDateTime value) {
		return value == null ? "-" : DAY_TIME.format(value);
	}

	static String one(Double value, String suffix) {
		return value == null ? "-" : String.format(Locale.ROOT, "%.1f", value) + suffix;
	}

	static ShellTable table(String... columns) {
		ShellTable table = new ShellTable().forceAscii();
		for (String column : columns) {
			table.column(column);
		}
		return table;
	}

	protected void printFeedback(List<Feedback> reviews) {
		if (reviews.isEmpty()) {
			out.println("No reviews.");
			return;
		}
		ShellTable table = table("ID", "User", "Trip", "Driver", "Driver/Service/Overall", "Comments", "Written",
				"Operator reply");
		for (Feedback f : reviews) {
			table.addRow().addContent(f.feedbackId(), f.userId(), "#" + f.tripId(), "#" + f.driverId(),
					f.driverRating() + " / " + f.serviceRating() + " / " + f.overallRating(), text(f.comments()),
					dateTime(f.createdAt()) + (f.updatedAt() == null ? "" : " (edited)"), text(f.reply()));
		}
		table.print(out);
	}

	protected void printComplaints(List<ComplaintTicket> tickets) {
		if (tickets.isEmpty()) {
			out.println("No complaints.");
			return;
		}
		ShellTable table = table("Ticket", "User", "Trip", "Category", "Subject", "Status", "Updated", "Staff note");
		for (ComplaintTicket t : tickets) {
			table.addRow().addContent("#" + t.ticketId(), t.userId(), t.tripId() == null ? "-" : "#" + t.tripId(),
					t.category(), t.subject(), t.status(), dateTime(t.updatedAt()), text(t.staffNote()));
		}
		table.print(out);
	}

	protected void printScores(List<DriverScore> scores) {
		if (scores.isEmpty()) {
			out.println("No drivers.");
			return;
		}
		ShellTable table = table("Driver", "Name", "Score", "Average rating", "Reviews", "Trips run", "On time", "Note");
		for (DriverScore s : scores) {
			table.addRow().addContent("#" + s.driverId(), s.driverName(), s.score() == null ? "-" : s.score() + "/100",
					one(s.averageRating(), "/10"), s.reviews(), s.tripsRun(), one(s.onTimePercent(), "%"),
					s.score() == null ? "no data yet" : s.provisional() ? "provisional: few reviews" : "");
		}
		table.print(out);
	}
}

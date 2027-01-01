package com.bookmybus.feedback.internal;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.bookmybus.api.dto.OperationsDashboard;
import com.bookmybus.api.dto.RouteLoad;

/** Writes the operations dashboard as CSV or PDF. Both use the same rows, so they always agree. */
public final class ReportWriter {

	private ReportWriter() {
	}

	public static byte[] csv(OperationsDashboard d) {
		StringBuilder out = new StringBuilder("Measure,Value\r\n");
		for (String[] row : figures(d)) {
			out.append(cell(row[0])).append(',').append(cell(row[1])).append("\r\n");
		}
		out.append("\r\nRoute,Trips,Seats offered,Seats sold,Seats filled (%)\r\n");
		for (RouteLoad r : d.routes()) {
			out.append(cell(r.route())).append(',').append(r.trips()).append(',').append(r.seatsOffered()).append(',')
					.append(r.seatsSold()).append(',').append(one(r.filledPercent())).append("\r\n");
		}
		return out.toString().getBytes(StandardCharsets.UTF_8);
	}

	public static byte[] pdf(OperationsDashboard d) {
		List<String> lines = new ArrayList<>();
		for (String[] row : figures(d)) {
			lines.add(String.format("%-28s %s", row[0], row[1]));
		}
		lines.add("");
		lines.add(String.format("%-36s %6s %8s %6s %8s", "Route", "Trips", "Offered", "Sold", "Filled"));
		for (RouteLoad r : d.routes()) {
			String route = r.route().length() > 36 ? r.route().substring(0, 33) + "..." : r.route();
			lines.add(String.format(Locale.ROOT, "%-36s %6d %8d %6d %7.1f%%", route, r.trips(), r.seatsOffered(),
					r.seatsSold(), r.filledPercent()));
		}
		return new SimplePdf("BookMyBus Operations Report", lines).toBytes();
	}

	/** The headline figures as label and value. */
	private static List<String[]> figures(OperationsDashboard d) {
		List<String[]> rows = new ArrayList<>();
		rows.add(new String[] { "Period", d.from() + " to " + d.to() });
		rows.add(new String[] { "Trips", String.valueOf(d.trips()) });
		rows.add(new String[] { "Trips cancelled", String.valueOf(d.cancelledTrips()) });
		rows.add(new String[] { "Trip cancellation rate (%)", one(d.cancellationRatePercent()) });
		rows.add(new String[] { "Trips delayed", String.valueOf(d.delayedTrips()) });
		rows.add(new String[] { "Seats sold", d.seatsSold() + " of " + d.seatsOffered() });
		rows.add(new String[] { "Seats filled (%)", one(d.seatsFilledPercent()) });
		boolean paid = d.payments() != null;
		rows.add(new String[] { "Collected (RM)", paid ? d.payments().collected().toPlainString() : "not available" });
		rows.add(new String[] { "Refunded (RM)", paid ? d.payments().refunded().toPlainString() : "not available" });
		rows.add(new String[] { "Net revenue (RM)", paid ? d.payments().net().toPlainString() : "not available" });
		rows.add(new String[] { "Reviews", String.valueOf(d.reviews()) });
		rows.add(new String[] { "Average overall rating", d.averageRating() == null ? "no reviews"
				: one(d.averageRating()) + " out of 10" });
		rows.add(new String[] { "Unresolved complaints now", String.valueOf(d.unresolvedComplaints()) });
		return rows;
	}

	private static String one(double value) {
		return String.format(Locale.ROOT, "%.1f", value);
	}

	/** Quotes a CSV cell. A leading = + - @ gets an apostrophe so a spreadsheet does not run it as a formula. */
	private static String cell(String value) {
		String v = value.matches("(?s)^[=+\\-@].*") ? "'" + value : value;
		return v.matches("(?s).*[\",\r\n].*") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
	}
}

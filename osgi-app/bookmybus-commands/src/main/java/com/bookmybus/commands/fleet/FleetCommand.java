package com.bookmybus.commands.fleet;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.karaf.shell.api.action.Action;
import org.apache.karaf.shell.api.action.lifecycle.Reference;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.dto.SeatMap;
import com.bookmybus.api.dto.TripAtRisk;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.exception.ScheduleConflictException;
import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.Trip;
import com.bookmybus.api.service.FleetService;

/**
 * Base of every Module 2 shell command. Karaf injects {@link FleetService} from the
 * OSGi service registry; the command only turns text into calls and prints the result.
 */
public abstract class FleetCommand implements Action {

	static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("EEE dd MMM yyyy HH:mm");
	static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final String RED = "\u001B[31m";
	private static final String GREEN = "\u001B[32m";
	private static final String YELLOW = "\u001B[33m";
	private static final String RESET = "\u001B[0m";

	@Reference
	protected FleetService fleet;

	protected final PrintStream out = System.out;

	@Override
	public Object execute() {
		try {
			run();
		} catch (ScheduleConflictException e) {
			error("Not allowed:");
			e.getReasons().forEach(r -> out.println("  - " + r));
		} catch (FleetException | IllegalArgumentException e) {
			error(e.getMessage());
		}
		return null;
	}

	protected abstract void run() throws FleetException;

	// ---------------- output helpers ----------------

	protected void ok(String message) {
		out.println(GREEN + message + RESET);
	}

	protected void warn(String message) {
		out.println(YELLOW + message + RESET);
	}

	protected void error(String message) {
		out.println(RED + "Error: " + message + RESET);
	}

	static String text(Object value) {
		return value == null ? "-" : value.toString();
	}

	static String dateTime(LocalDateTime value) {
		return value == null ? "-" : DAY_TIME.format(value);
	}

	/** A date, marked when it has passed or falls within 30 days. */
	static String expiry(LocalDate date) {
		if (date == null) {
			return "-";
		}
		LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kuala_Lumpur"));
		if (date.isBefore(today)) {
			return date + " (EXPIRED)";
		}
		return date.isAfter(today.plusDays(30)) ? date.toString() : date + " (due soon)";
	}

	protected void printTrips(List<Trip> trips) {
		if (trips.isEmpty()) {
			out.println("No trips.");
			return;
		}
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("Departure");
		table.column("Arrival");
		table.column("Route");
		table.column("Bus");
		table.column("Driver");
		table.column("Seats left");
		table.column("Status");
		for (Trip t : trips) {
			String status = t.getStatus().name();
			if (t.getDelayMinutes() > 0) {
				status += " +" + t.getDelayMinutes() + "min";
			}
			if (t.getStatusReason() != null) {
				status += " (" + t.getStatusReason() + ")";
			}
			table.addRow().addContent(t.getTripId(), dateTime(t.getDepartureTime()), TIME.format(t.getArrivalTime()),
					t.getRouteName() + (t.getTimetableId() != null ? " [TT" + t.getTimetableId() + "]" : ""),
					t.getPlateNumber(), t.getDriverName(), t.getAvailableSeats() + "/" + t.getTotalSeats(), status);
		}
		table.print(out);
	}

	protected void printTrip(Trip t) {
		printTrips(List.of(t));
	}

	protected void printBuses(List<Bus> buses) {
		if (buses.isEmpty()) {
			out.println("No buses.");
			return;
		}
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("Plate");
		table.column("Name");
		table.column("Type");
		table.column("Seat layout");
		table.column("Seats");
		table.column("Status");
		table.column("Road tax");
		table.column("Permit");
		table.column("Next service");
		for (Bus b : buses) {
			table.addRow().addContent(b.getBusId(), b.getPlateNumber(), text(b.getBusName()), text(b.getBusType()),
					text(b.getSeatLayoutName()), b.getSeats(), b.getStatus(), expiry(b.getRoadTaxExpiry()),
					expiry(b.getPermitExpiry()), expiry(b.getNextServiceDue()));
		}
		table.print(out);
	}

	protected void printDrivers(List<Driver> drivers) {
		if (drivers.isEmpty()) {
			out.println("No drivers.");
			return;
		}
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("Name");
		table.column("Licence");
		table.column("Licence expiry");
		table.column("Phone");
		table.column("Status");
		for (Driver d : drivers) {
			table.addRow().addContent(d.getDriverId(), d.getFullName(), d.getLicenceNumber(),
					expiry(d.getLicenceExpiry()), text(d.getPhone()), d.getStatus());
		}
		table.print(out);
	}

	protected void printTripsAtRisk(List<TripAtRisk> trips) {
		ShellTable table = new ShellTable().forceAscii();
		table.column("Trip");
		table.column("Departure");
		table.column("Route");
		table.column("Bus");
		table.column("Driver");
		table.column("Problem").maxSize(90).wrap();
		for (TripAtRisk t : trips) {
			table.addRow().addContent("#" + t.tripId(), dateTime(t.departureTime()), t.route(), t.plateNumber(),
					t.driverName(), String.join("; ", t.issues()));
		}
		table.print(out);
	}

	protected void printSeatMap(SeatMap map) {
		out.println(map.layoutName() + " - " + map.layoutType() + " - " + map.totalSeats() + " seats   (front of bus)");
		for (List<String> row : map.rows()) {
			StringBuilder line = new StringBuilder("  ");
			for (String seat : row) {
				line.append(seat == null ? "  |  " : String.format("[%-3s]", seat));
			}
			out.println(line);
		}
	}
}

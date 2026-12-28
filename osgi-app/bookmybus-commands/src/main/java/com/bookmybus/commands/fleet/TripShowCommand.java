package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Trip;

@Service
@Command(scope = "fleet", name = "trip-show", description = "Show one trip")
public class TripShowCommand extends FleetCommand {

	@Argument(index = 0, name = "tripId", required = true)
	Long tripId;

	@Override
	protected void run() throws FleetException {
		Trip t = fleet.getTrip(tripId);
		printTrip(t);
		out.println("Scheduled departure: " + dateTime(t.getScheduledDepartureTime()) + ", booked seats: "
				+ t.getBookedSeats() + (t.getTimetableId() != null ? ", from timetable #" + t.getTimetableId() : ""));
	}
}

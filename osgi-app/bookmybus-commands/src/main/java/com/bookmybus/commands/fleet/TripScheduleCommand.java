package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.TripRequest;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Trip;

@Service
@Command(scope = "fleet", name = "trip-schedule", description = "Schedule a trip, e.g. fleet:trip-schedule 1 1 1 \"2027-01-05 08:00\"")
public class TripScheduleCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Argument(index = 1, name = "busId", required = true)
	Long busId;

	@Argument(index = 2, name = "driverId", required = true)
	Long driverId;

	@Argument(index = 3, name = "departure", required = true, description = "\"yyyy-MM-dd HH:mm\"")
	String departure;

	@Option(name = "--arrival", description = "Default: departure + the route's travel time")
	String arrival;

	@Override
	protected void run() throws FleetException {
		Trip trip = fleet.scheduleTrip(new TripRequest(routeId, busId, driverId, Parse.dateTime(departure),
				Parse.dateTime(arrival)));
		ok("Trip #" + trip.getTripId() + " scheduled");
		printTrip(trip);
	}
}

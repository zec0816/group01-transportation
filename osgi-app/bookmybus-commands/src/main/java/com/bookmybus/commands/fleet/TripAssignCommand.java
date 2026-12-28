package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Trip;

@Service
@Command(scope = "fleet", name = "trip-assign", description = "Give a trip another bus and/or driver, e.g. fleet:trip-assign 7 --bus 1")
public class TripAssignCommand extends FleetCommand {

	@Argument(index = 0, name = "tripId", required = true)
	Long tripId;

	@Option(name = "--bus", description = "New bus id")
	Long busId;

	@Option(name = "--driver", description = "New driver id")
	Long driverId;

	@Override
	protected void run() throws FleetException {
		Trip trip = fleet.assignBusAndDriver(tripId, busId, driverId);
		ok("Trip #" + tripId + " reassigned");
		printTrip(trip);
	}
}

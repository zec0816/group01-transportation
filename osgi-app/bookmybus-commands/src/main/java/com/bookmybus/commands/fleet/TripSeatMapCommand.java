package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "trip-seatmap", description = "Seat map of the bus running a trip")
public class TripSeatMapCommand extends FleetCommand {

	@Argument(index = 0, name = "tripId", required = true)
	Long tripId;

	@Override
	protected void run() throws FleetException {
		printSeatMap(fleet.getTripSeatMap(tripId));
	}
}

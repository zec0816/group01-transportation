package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "trip-complete", description = "Mark a departed trip as completed")
public class TripCompleteCommand extends FleetCommand {

	@Argument(index = 0, name = "tripId", required = true)
	Long tripId;

	@Override
	protected void run() throws FleetException {
		printTrip(fleet.markCompleted(tripId));
	}
}

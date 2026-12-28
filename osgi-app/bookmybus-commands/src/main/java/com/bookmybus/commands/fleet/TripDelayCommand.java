package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.TripDisruption;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "trip-delay", description = "Delay a trip and notify its passengers, e.g. fleet:trip-delay 3 30 \"Heavy traffic\"")
public class TripDelayCommand extends FleetCommand {

	@Argument(index = 0, name = "tripId", required = true)
	Long tripId;

	@Argument(index = 1, name = "minutes", required = true)
	int minutes;

	@Argument(index = 2, name = "reason", required = true)
	String reason;

	@Override
	protected void run() throws FleetException {
		TripDisruption result = fleet.delayTrip(tripId, minutes, reason);
		ok("Trip #" + tripId + " delayed by " + minutes + " min; now departs " + dateTime(result.trip().getDepartureTime()));
		TripCancelCommand.reportNotices(this, result);
	}
}

package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.TripDisruption;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "trip-cancel", description = "Cancel a trip and notify its passengers")
public class TripCancelCommand extends FleetCommand {

	@Argument(index = 0, name = "tripId", required = true)
	Long tripId;

	@Argument(index = 1, name = "reason", required = true)
	String reason;

	@Override
	protected void run() throws FleetException {
		TripDisruption result = fleet.cancelTrip(tripId, reason);
		ok("Trip #" + tripId + " cancelled");
		reportNotices(this, result);
	}

	static void reportNotices(FleetCommand command, TripDisruption result) {
		command.out.println(result.passengersNotified() + " passenger(s) notified"
				+ (result.notificationServiceAvailable() ? " through FeedbackService (Module 5)"
						: " (no notification module installed: the notices were written to the log)"));
	}
}

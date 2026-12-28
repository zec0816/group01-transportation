package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.completers.StringsCompleter;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.TripStatus;

@Service
@Command(scope = "fleet", name = "trip-list", description = "List trips, optionally filtered")
public class TripListCommand extends FleetCommand {

	@Option(name = "--date")
	String date;

	@Option(name = "--route", description = "Route id")
	Long routeId;

	@Option(name = "--status", description = "SCHEDULED, DELAYED, DEPARTED, COMPLETED or CANCELLED")
	@Completion(value = StringsCompleter.class, values = { "SCHEDULED", "DELAYED", "DEPARTED", "COMPLETED", "CANCELLED" })
	String status;

	@Override
	protected void run() throws FleetException {
		printTrips(fleet.listTrips(Parse.date(date), routeId, Parse.enumValue(TripStatus.class, status)));
	}
}

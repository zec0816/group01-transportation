package com.bookmybus.commands.fleet;

import java.util.List;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.TripAtRisk;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "trips-at-risk", description = "Upcoming trips whose bus or driver can no longer run them")
public class TripsAtRiskCommand extends FleetCommand {

	@Option(name = "--days", description = "How many days ahead (default 14)")
	int days = 14;

	@Override
	protected void run() throws FleetException {
		List<TripAtRisk> trips = fleet.getTripsAtRisk(days);
		if (trips.isEmpty()) {
			ok("All trips in the next " + days + " days are fine");
			return;
		}
		warn(trips.size() + " trip(s) need attention (fix with fleet:trip-assign):");
		printTripsAtRisk(trips);
	}
}

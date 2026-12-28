package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "trip-search", description = "Upcoming trips serving from -> to on a date (stops count), e.g. fleet:trip-search Ipoh Penang 2027-01-05")
public class TripSearchCommand extends FleetCommand {

	@Argument(index = 0, name = "from", required = true)
	String from;

	@Argument(index = 1, name = "to", required = true)
	String to;

	@Argument(index = 2, name = "date", required = true)
	String date;

	@Override
	protected void run() throws FleetException {
		printTrips(fleet.searchTrips(from, to, Parse.date(date)));
	}
}

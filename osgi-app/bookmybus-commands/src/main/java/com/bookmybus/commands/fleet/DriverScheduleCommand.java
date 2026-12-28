package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "driver-schedule", description = "A driver's trips (default: the next 7 days)")
public class DriverScheduleCommand extends FleetCommand {

	@Argument(index = 0, name = "driverId", required = true)
	Long driverId;

	@Option(name = "--from")
	String from;

	@Option(name = "--to")
	String to;

	@Override
	protected void run() throws FleetException {
		out.println("Roster of " + fleet.getDriver(driverId).getFullName() + ":");
		printTrips(fleet.getDriverSchedule(driverId, Parse.date(from), Parse.date(to)));
	}
}

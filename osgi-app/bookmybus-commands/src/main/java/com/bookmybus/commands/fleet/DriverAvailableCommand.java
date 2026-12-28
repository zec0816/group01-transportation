package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "driver-available", description = "Drivers free and licensed between two times")
public class DriverAvailableCommand extends FleetCommand {

	@Argument(index = 0, name = "from", required = true, description = "\"yyyy-MM-dd HH:mm\"")
	String from;

	@Argument(index = 1, name = "to", required = true, description = "\"yyyy-MM-dd HH:mm\"")
	String to;

	@Override
	protected void run() throws FleetException {
		printDrivers(fleet.getAvailableDrivers(Parse.dateTime(from), Parse.dateTime(to)));
	}
}

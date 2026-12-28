package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "bus-available", description = "Buses free and road-worthy between two times, e.g. fleet:bus-available \"tomorrow 08:00\" \"tomorrow 13:00\"")
public class BusAvailableCommand extends FleetCommand {

	@Argument(index = 0, name = "from", required = true, description = "\"yyyy-MM-dd HH:mm\"")
	String from;

	@Argument(index = 1, name = "to", required = true, description = "\"yyyy-MM-dd HH:mm\"")
	String to;

	@Override
	protected void run() throws FleetException {
		printBuses(fleet.getAvailableBuses(Parse.dateTime(from), Parse.dateTime(to)));
	}
}

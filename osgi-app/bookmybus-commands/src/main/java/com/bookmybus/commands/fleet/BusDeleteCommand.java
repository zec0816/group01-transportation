package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "bus-delete", description = "Delete a bus with no trips or timetables (otherwise retire it)")
public class BusDeleteCommand extends FleetCommand {

	@Argument(index = 0, name = "busId", required = true)
	Long busId;

	@Override
	protected void run() throws FleetException {
		fleet.deleteBus(busId);
		ok("Bus #" + busId + " deleted");
	}
}

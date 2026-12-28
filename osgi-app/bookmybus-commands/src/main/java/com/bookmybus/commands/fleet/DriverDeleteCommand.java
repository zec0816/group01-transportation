package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "driver-delete", description = "Delete a driver with no trips or timetables (otherwise set INACTIVE)")
public class DriverDeleteCommand extends FleetCommand {

	@Argument(index = 0, name = "driverId", required = true)
	Long driverId;

	@Override
	protected void run() throws FleetException {
		fleet.deleteDriver(driverId);
		ok("Driver #" + driverId + " deleted");
	}
}

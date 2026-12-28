package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "stop-remove", description = "Remove a stop from a route (see fleet:route-show for stop ids)")
public class StopRemoveCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Argument(index = 1, name = "stopId", required = true)
	Long stopId;

	@Override
	protected void run() throws FleetException {
		fleet.removeStop(routeId, stopId);
		ok("Stop #" + stopId + " removed from route #" + routeId);
	}
}

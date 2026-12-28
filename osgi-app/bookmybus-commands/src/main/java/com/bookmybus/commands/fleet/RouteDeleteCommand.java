package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "route-delete", description = "Delete a route that no trip or timetable uses")
public class RouteDeleteCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Override
	protected void run() throws FleetException {
		fleet.deleteRoute(routeId);
		ok("Route #" + routeId + " deleted");
	}
}

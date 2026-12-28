package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.RouteDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Route;

@Service
@Command(scope = "fleet", name = "route-update", description = "Change a route; only the options given are changed")
public class RouteUpdateCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Option(name = "--from")
	String from;

	@Option(name = "--to")
	String to;

	@Option(name = "--distance", description = "Distance in km")
	Integer distanceKm;

	@Option(name = "--duration", description = "Travel time in minutes")
	Integer durationMinutes;

	@Override
	protected void run() throws FleetException {
		Route route = fleet.saveRoute(new RouteDTO(routeId, from, to, distanceKm, durationMinutes));
		ok("Route #" + route.getRouteId() + " " + route.getName() + " updated");
	}
}

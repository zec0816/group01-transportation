package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.RouteDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Route;

@Service
@Command(scope = "fleet", name = "route-add", description = "Add a route, e.g. fleet:route-add \"Kuala Lumpur\" Penang 355 300")
public class RouteAddCommand extends FleetCommand {

	@Argument(index = 0, name = "from", required = true, description = "Origin")
	String from;

	@Argument(index = 1, name = "to", required = true, description = "Destination")
	String to;

	@Argument(index = 2, name = "distanceKm", required = true, description = "Distance in km")
	Integer distanceKm;

	@Argument(index = 3, name = "durationMinutes", required = true, description = "Travel time in minutes")
	Integer durationMinutes;

	@Override
	protected void run() throws FleetException {
		Route route = fleet.saveRoute(new RouteDTO(null, from, to, distanceKm, durationMinutes));
		ok("Route #" + route.getRouteId() + " " + route.getName() + " added");
	}
}

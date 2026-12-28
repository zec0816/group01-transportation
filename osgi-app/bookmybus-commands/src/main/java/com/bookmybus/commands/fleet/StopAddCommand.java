package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.StopDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.RouteStop;

@Service
@Command(scope = "fleet", name = "stop-add", description = "Add an intermediate stop, e.g. fleet:stop-add 1 Ipoh --km 205 --minutes 160")
public class StopAddCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Argument(index = 1, name = "stopName", required = true)
	String stopName;

	@Option(name = "--order", description = "Position along the route (default: after the last stop)")
	Integer order;

	@Option(name = "--km", description = "Distance from the origin in km")
	Integer km;

	@Option(name = "--minutes", description = "Travel time from the origin in minutes")
	Integer minutes;

	@Override
	protected void run() throws FleetException {
		RouteStop stop = fleet.addStop(routeId, new StopDTO(stopName, order, km, minutes));
		ok("Stop #" + stop.getStopId() + " " + stop.getStopName() + " added as stop " + stop.getStopOrder()
				+ " of route #" + routeId);
	}
}

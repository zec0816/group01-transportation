package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.RouteStop;

@Service
@Command(scope = "fleet", name = "route-show", description = "Show a route and its stops")
public class RouteShowCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Override
	protected void run() throws FleetException {
		Route r = fleet.getRoute(routeId);
		out.println("Route #" + r.getRouteId() + ": " + r.getName() + ", " + text(r.getDistanceKm()) + " km, "
				+ text(r.getDurationMinutes()) + " min");
		ShellTable table = new ShellTable().forceAscii();
		table.column("Order");
		table.column("Stop ID");
		table.column("Stop");
		table.column("Km from origin");
		table.column("Minutes from origin");
		table.addRow().addContent("start", "-", r.getRouteFrom(), 0, 0);
		for (RouteStop s : r.getStops()) {
			table.addRow().addContent(s.getStopOrder(), s.getStopId(), s.getStopName(), text(s.getKmFromOrigin()),
					text(s.getMinutesFromOrigin()));
		}
		table.addRow().addContent("end", "-", r.getRouteTo(), text(r.getDistanceKm()), text(r.getDurationMinutes()));
		table.print(out);
	}
}

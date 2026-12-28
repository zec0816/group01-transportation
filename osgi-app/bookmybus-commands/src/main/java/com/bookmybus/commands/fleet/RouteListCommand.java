package com.bookmybus.commands.fleet;

import java.util.stream.Collectors;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Route;
import com.bookmybus.api.model.RouteStop;

@Service
@Command(scope = "fleet", name = "route-list", description = "List routes with their stops")
public class RouteListCommand extends FleetCommand {

	@Override
	protected void run() throws FleetException {
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("From");
		table.column("To");
		table.column("Km");
		table.column("Minutes");
		table.column("Stops (in order)");
		for (Route r : fleet.listRoutes()) {
			String stops = r.getStops().stream().map(RouteStop::getStopName).collect(Collectors.joining(" > "));
			table.addRow().addContent(r.getRouteId(), r.getRouteFrom(), r.getRouteTo(), text(r.getDistanceKm()),
					text(r.getDurationMinutes()), stops.isEmpty() ? "-" : stops);
		}
		table.emptyTableText("No routes yet. Add one with fleet:route-add");
		table.print(out);
	}
}

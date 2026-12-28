package com.bookmybus.commands.fleet;

import java.util.List;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.dto.FleetAlert;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "fleet-alerts", description = "Road tax, permits, services and licences expired or due soon")
public class FleetAlertsCommand extends FleetCommand {

	@Option(name = "--days", description = "Look-ahead window (default from configuration, 30)")
	int days = -1;

	@Override
	protected void run() throws FleetException {
		List<FleetAlert> alerts = fleet.flagExpiringDocuments(days);
		if (alerts.isEmpty()) {
			ok("Nothing expires in this window");
			return;
		}
		ShellTable table = new ShellTable().forceAscii();
		table.column("Bus / driver");
		table.column("Item");
		table.column("Due");
		table.column("Days left");
		table.column("Severity");
		for (FleetAlert a : alerts) {
			table.addRow().addContent(a.subject() + " " + a.name(), a.item(), a.dueDate(), a.daysLeft(), a.severity());
		}
		table.print(out);
	}
}

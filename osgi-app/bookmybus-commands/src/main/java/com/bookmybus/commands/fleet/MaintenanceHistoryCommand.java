package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.MaintenanceRecord;

@Service
@Command(scope = "fleet", name = "maintenance-history", description = "Workshop records of a bus")
public class MaintenanceHistoryCommand extends FleetCommand {

	@Argument(index = 0, name = "busId", required = true)
	Long busId;

	@Override
	protected void run() throws FleetException {
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("Type");
		table.column("Description");
		table.column("Start");
		table.column("Expected end");
		table.column("Completed");
		table.column("Cost (RM)");
		table.column("Status");
		for (MaintenanceRecord r : fleet.getMaintenanceHistory(busId)) {
			table.addRow().addContent(r.getRecordId(), r.getMaintenanceType(), text(r.getDescription()), r.getStartDate(),
					text(r.getExpectedEndDate()), text(r.getCompletedDate()), text(r.getCost()), r.isOpen() ? "OPEN" : "DONE");
		}
		table.emptyTableText("No maintenance recorded for this bus");
		table.print(out);
	}
}

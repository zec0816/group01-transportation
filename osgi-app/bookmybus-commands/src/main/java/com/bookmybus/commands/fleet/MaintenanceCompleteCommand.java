package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.MaintenanceRecord;

@Service
@Command(scope = "fleet", name = "maintenance-complete", description = "Close a workshop record; a ROUTINE_SERVICE also resets the next service date")
public class MaintenanceCompleteCommand extends FleetCommand {

	@Argument(index = 0, name = "recordId", required = true)
	Long recordId;

	@Option(name = "--date", description = "Completion date (default today)")
	String date;

	@Option(name = "--cost", description = "Cost in RM")
	String cost;

	@Option(name = "--next-service", description = "Next service due date")
	String nextService;

	@Override
	protected void run() throws FleetException {
		MaintenanceRecord r = fleet.completeMaintenance(recordId, Parse.date(date), Parse.money(cost),
				Parse.date(nextService));
		ok("Record #" + r.getRecordId() + " completed on " + r.getCompletedDate() + "; " + r.getPlateNumber()
				+ " is back in service from " + r.getCompletedDate().plusDays(1));
	}
}

package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.completers.StringsCompleter;

import com.bookmybus.api.dto.MaintenanceDTO;
import com.bookmybus.api.dto.MaintenanceResult;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.MaintenanceType;

@Service
@Command(scope = "fleet", name = "maintenance-start", description = "Send a bus to the workshop, e.g. fleet:maintenance-start 2 REPAIR 2027-01-06 --end 2027-01-07 --desc \"Air-cond\"")
public class MaintenanceStartCommand extends FleetCommand {

	@Argument(index = 0, name = "busId", required = true)
	Long busId;

	@Argument(index = 1, name = "type", required = true, description = "ROUTINE_SERVICE, REPAIR or INSPECTION")
	@Completion(value = StringsCompleter.class, values = { "ROUTINE_SERVICE", "REPAIR", "INSPECTION" })
	String type;

	@Argument(index = 2, name = "startDate", required = true)
	String startDate;

	@Option(name = "--end", description = "Expected end date (default: until completed)")
	String endDate;

	@Option(name = "--desc", description = "What is being done")
	String description;

	@Override
	protected void run() throws FleetException {
		MaintenanceResult result = fleet.startMaintenance(new MaintenanceDTO(busId,
				Parse.enumValue(MaintenanceType.class, type), description, Parse.date(startDate), Parse.date(endDate)));
		ok("Maintenance record #" + result.record().getRecordId() + " opened for " + result.record().getPlateNumber());
		if (result.tripsNeedingReassignment().isEmpty()) {
			out.println("No upcoming trips are affected.");
		} else {
			warn(result.tripsNeedingReassignment().size() + " upcoming trip(s) now need another bus:");
			printTripsAtRisk(result.tripsNeedingReassignment());
		}
	}
}

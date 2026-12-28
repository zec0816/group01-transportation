package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "timetable-deactivate", description = "Stop a timetable from generating more trips")
public class TimetableDeactivateCommand extends FleetCommand {

	@Argument(index = 0, name = "timetableId", required = true)
	Long timetableId;

	@Override
	protected void run() throws FleetException {
		fleet.deactivateTimetable(timetableId);
		ok("Timetable #" + timetableId + " deactivated; trips already generated are kept");
	}
}

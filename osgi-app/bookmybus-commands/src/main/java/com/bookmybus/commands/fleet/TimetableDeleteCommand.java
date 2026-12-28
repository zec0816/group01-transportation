package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "timetable-delete", description = "Delete a timetable that has not generated trips")
public class TimetableDeleteCommand extends FleetCommand {

	@Argument(index = 0, name = "timetableId", required = true)
	Long timetableId;

	@Override
	protected void run() throws FleetException {
		fleet.deleteTimetable(timetableId);
		ok("Timetable #" + timetableId + " deleted");
	}
}

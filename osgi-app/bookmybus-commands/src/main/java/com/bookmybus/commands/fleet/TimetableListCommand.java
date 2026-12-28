package com.bookmybus.commands.fleet;

import java.util.stream.Collectors;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Timetable;

@Service
@Command(scope = "fleet", name = "timetable-list", description = "List timetables")
public class TimetableListCommand extends FleetCommand {

	@Override
	protected void run() throws FleetException {
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("Route");
		table.column("Departs");
		table.column("Days");
		table.column("Valid");
		table.column("Bus");
		table.column("Driver");
		table.column("Status");
		for (Timetable t : fleet.listTimetables()) {
			String days = t.getOperatingDays().stream().map(d -> d.name().substring(0, 3)).collect(Collectors.joining(","));
			table.addRow().addContent(t.getTimetableId(), t.getRouteName(), TIME.format(t.getDepartureTime()), days,
					t.getValidFrom() + " to " + t.getValidTo(), t.getPlateNumber(), t.getDriverName(),
					t.isActive() ? "ACTIVE" : "INACTIVE");
		}
		table.emptyTableText("No timetables yet. Add one with fleet:timetable-add");
		table.print(out);
	}
}

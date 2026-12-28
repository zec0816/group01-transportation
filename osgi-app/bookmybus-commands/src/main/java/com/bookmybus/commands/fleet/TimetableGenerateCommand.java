package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.dto.GenerationResult;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "timetable-generate", description = "Turn a timetable into dated trips; dates that cannot run are skipped with the reason")
public class TimetableGenerateCommand extends FleetCommand {

	@Argument(index = 0, name = "timetableId", required = true)
	Long timetableId;

	@Option(name = "--from", description = "Default: today or the start of the timetable")
	String from;

	@Option(name = "--to", description = "Default: the end of the timetable")
	String to;

	@Override
	protected void run() throws FleetException {
		GenerationResult r = fleet.generateTimetable(timetableId, Parse.date(from), Parse.date(to));
		out.println("Timetable #" + timetableId + ", " + r.from() + " to " + r.to() + ": " + r.created().size()
				+ " created, " + r.skipped().size() + " skipped");
		ShellTable table = new ShellTable().forceAscii();
		table.column("Date");
		table.column("Result").maxSize(100).wrap();
		r.created().forEach(t -> table.addRow().addContent(t.departureTime().toLocalDate(),
				"Created trip #" + t.tripId() + " (" + TIME.format(t.departureTime()) + " - " + TIME.format(t.arrivalTime()) + ")"));
		r.skipped().forEach(s -> table.addRow().addContent(s.date(), "SKIPPED: " + String.join("; ", s.reasons())));
		table.print(out);
	}
}

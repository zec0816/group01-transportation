package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.TimetableRequest;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Timetable;

@Service
@Command(scope = "fleet", name = "timetable-add", description = "Recurring departure, e.g. fleet:timetable-add 1 2 2 08:00 MON,WED,FRI 2027-01-04 2027-01-17")
public class TimetableAddCommand extends FleetCommand {

	@Argument(index = 0, name = "routeId", required = true)
	Long routeId;

	@Argument(index = 1, name = "busId", required = true)
	Long busId;

	@Argument(index = 2, name = "driverId", required = true)
	Long driverId;

	@Argument(index = 3, name = "time", required = true, description = "Departure time HH:mm")
	String time;

	@Argument(index = 4, name = "days", required = true, description = "MON,WED,FRI or MON-FRI or DAILY/WEEKDAYS/WEEKENDS")
	String days;

	@Argument(index = 5, name = "validFrom", required = true)
	String validFrom;

	@Argument(index = 6, name = "validTo", required = true)
	String validTo;

	@Override
	protected void run() throws FleetException {
		Timetable t = fleet.saveTimetable(new TimetableRequest(routeId, busId, driverId, Parse.time(time),
				Parse.days(days), Parse.date(validFrom), Parse.date(validTo)));
		ok("Timetable #" + t.getTimetableId() + " created. Turn it into trips with fleet:timetable-generate "
				+ t.getTimetableId());
	}
}

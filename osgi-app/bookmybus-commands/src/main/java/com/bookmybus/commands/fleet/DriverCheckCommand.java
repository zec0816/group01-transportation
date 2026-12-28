package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.ComplianceReport;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "driver-check", description = "Can this driver drive on a date?")
public class DriverCheckCommand extends FleetCommand {

	@Argument(index = 0, name = "driverId", required = true)
	Long driverId;

	@Option(name = "--date", description = "Date to check (default today)")
	String date;

	@Override
	protected void run() throws FleetException {
		ComplianceReport r = fleet.checkDriver(driverId, Parse.date(date));
		if (r.compliant()) {
			ok(r.name() + " can drive on " + r.date());
		} else {
			error(r.name() + " cannot drive on " + r.date() + ":");
			r.issues().forEach(i -> out.println("  - " + i));
		}
	}
}

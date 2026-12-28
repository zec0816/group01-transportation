package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.ComplianceReport;
import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "bus-check", description = "Can this bus run trips on a date? Lists every blocking reason")
public class BusCheckCommand extends FleetCommand {

	@Argument(index = 0, name = "busId", required = true)
	Long busId;

	@Option(name = "--date", description = "Date to check (default today)")
	String date;

	@Override
	protected void run() throws FleetException {
		report(fleet.checkBus(busId, Parse.date(date)));
	}

	void report(ComplianceReport r) {
		if (r.compliant()) {
			ok(r.name() + " can run trips on " + r.date());
		} else {
			error(r.name() + " cannot run trips on " + r.date() + ":");
			r.issues().forEach(i -> out.println("  - " + i));
		}
	}
}

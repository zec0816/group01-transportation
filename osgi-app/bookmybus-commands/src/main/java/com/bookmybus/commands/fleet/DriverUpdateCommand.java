package com.bookmybus.commands.fleet;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.completers.StringsCompleter;

import com.bookmybus.api.dto.DriverDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Driver;
import com.bookmybus.api.model.DriverStatus;

@Service
@Command(scope = "fleet", name = "driver-update", description = "Change a driver; only the options given are changed")
public class DriverUpdateCommand extends FleetCommand {

	@Argument(index = 0, name = "driverId", required = true)
	Long driverId;

	@Option(name = "--name")
	String fullName;

	@Option(name = "--licence")
	String licence;

	@Option(name = "--licence-expiry")
	String licenceExpiry;

	@Option(name = "--phone")
	String phone;

	@Option(name = "--status", description = "ACTIVE, ON_LEAVE or INACTIVE")
	@Completion(value = StringsCompleter.class, values = { "ACTIVE", "ON_LEAVE", "INACTIVE" })
	String status;

	@Override
	protected void run() throws FleetException {
		Driver d = fleet.saveDriver(new DriverDTO(driverId, fullName, licence, Parse.date(licenceExpiry), phone,
				Parse.enumValue(DriverStatus.class, status)));
		ok("Driver #" + d.getDriverId() + " " + d.getFullName() + " updated");
		printDrivers(List.of(d));
	}
}

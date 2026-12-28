package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.DriverDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Driver;

@Service
@Command(scope = "fleet", name = "driver-add", description = "Add a driver, e.g. fleet:driver-add \"Ahmad Faiz\" D1234567 2028-06-30 --phone 0123456789")
public class DriverAddCommand extends FleetCommand {

	@Argument(index = 0, name = "fullName", required = true)
	String fullName;

	@Argument(index = 1, name = "licence", required = true, description = "Licence number")
	String licence;

	@Argument(index = 2, name = "licenceExpiry", required = true, description = "Licence expiry date")
	String licenceExpiry;

	@Option(name = "--phone", description = "Malaysian mobile number")
	String phone;

	@Override
	protected void run() throws FleetException {
		Driver d = fleet.saveDriver(new DriverDTO(null, fullName, licence, Parse.date(licenceExpiry), phone, null));
		ok("Driver #" + d.getDriverId() + " " + d.getFullName() + " added");
	}
}

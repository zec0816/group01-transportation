package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "driver-list", description = "List drivers")
public class DriverListCommand extends FleetCommand {

	@Override
	protected void run() throws FleetException {
		printDrivers(fleet.listDrivers());
	}
}

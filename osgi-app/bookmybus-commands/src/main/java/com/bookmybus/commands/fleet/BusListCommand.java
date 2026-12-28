package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.completers.StringsCompleter;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.BusType;

@Service
@Command(scope = "fleet", name = "bus-list", description = "List buses, optionally only one type")
public class BusListCommand extends FleetCommand {

	@Option(name = "--type", description = "AC, NON_AC, SLEEPER or DOUBLE_DECKER")
	@Completion(value = StringsCompleter.class, values = { "AC", "NON_AC", "SLEEPER", "DOUBLE_DECKER" })
	String type;

	@Override
	protected void run() throws FleetException {
		printBuses(type == null ? fleet.listBuses() : fleet.getBusesByType(Parse.enumValue(BusType.class, type)));
	}
}

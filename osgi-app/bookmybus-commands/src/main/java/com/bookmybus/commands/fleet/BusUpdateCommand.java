package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.completers.StringsCompleter;

import com.bookmybus.api.dto.BusDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Bus;
import com.bookmybus.api.model.BusStatus;
import com.bookmybus.api.model.BusType;

@Service
@Command(scope = "fleet", name = "bus-update", description = "Change a bus; only the options given are changed")
public class BusUpdateCommand extends FleetCommand {

	@Argument(index = 0, name = "busId", required = true)
	Long busId;

	@Option(name = "--plate")
	String plate;

	@Option(name = "--name")
	String name;

	@Option(name = "--type", description = "AC, NON_AC, SLEEPER or DOUBLE_DECKER")
	@Completion(value = StringsCompleter.class, values = { "AC", "NON_AC", "SLEEPER", "DOUBLE_DECKER" })
	String type;

	@Option(name = "--layout", description = "Seat layout id")
	Long layoutId;

	@Option(name = "--status", description = "ACTIVE or RETIRED")
	@Completion(value = StringsCompleter.class, values = { "ACTIVE", "RETIRED" })
	String status;

	@Override
	protected void run() throws FleetException {
		Bus bus = fleet.saveBus(new BusDTO(busId, plate, name, Parse.enumValue(BusType.class, type), layoutId,
				Parse.enumValue(BusStatus.class, status), null, null, null));
		ok("Bus #" + bus.getBusId() + " " + bus.getPlateNumber() + " updated");
		printBuses(java.util.List.of(bus));
	}
}

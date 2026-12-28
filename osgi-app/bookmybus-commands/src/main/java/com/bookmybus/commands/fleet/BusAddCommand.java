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
import com.bookmybus.api.model.BusType;

@Service
@Command(scope = "fleet", name = "bus-add", description = "Add a bus, e.g. fleet:bus-add \"WXY 1234\" 1 --name \"Express 1\" --type AC --road-tax 2027-11-30 --permit 2027-12-31")
public class BusAddCommand extends FleetCommand {

	@Argument(index = 0, name = "plate", required = true, description = "Malaysian plate number")
	String plate;

	@Argument(index = 1, name = "layoutId", required = true, description = "Seat layout (see fleet:layout-list)")
	Long layoutId;

	@Option(name = "--name")
	String name;

	@Option(name = "--type", description = "AC, NON_AC, SLEEPER or DOUBLE_DECKER")
	@Completion(value = StringsCompleter.class, values = { "AC", "NON_AC", "SLEEPER", "DOUBLE_DECKER" })
	String type;

	@Option(name = "--road-tax", description = "Road tax expiry date")
	String roadTax;

	@Option(name = "--permit", description = "Operating permit expiry date")
	String permit;

	@Option(name = "--next-service", description = "Next service due date")
	String nextService;

	@Override
	protected void run() throws FleetException {
		Bus bus = fleet.saveBus(new BusDTO(null, plate, name, Parse.enumValue(BusType.class, type), layoutId, null,
				Parse.date(roadTax), Parse.date(permit), Parse.date(nextService)));
		ok("Bus #" + bus.getBusId() + " " + bus.getPlateNumber() + " added with " + bus.getSeats() + " seats");
		if (bus.getRoadTaxExpiry() == null || bus.getPermitExpiry() == null) {
			warn("Note: a bus without road tax and permit dates cannot be given trips (fleet:bus-documents)");
		}
	}
}

package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Completion;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.completers.StringsCompleter;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.LayoutType;
import com.bookmybus.api.model.SeatLayout;

@Service
@Command(scope = "fleet", name = "layout-add", description = "Create a seat layout template, e.g. fleet:layout-add VIP_2_1 8")
public class LayoutAddCommand extends FleetCommand {

	@Argument(index = 0, name = "type", required = true, description = "VIP_2_1 or STANDARD_2_2")
	@Completion(value = StringsCompleter.class, values = { "VIP_2_1", "STANDARD_2_2" })
	String type;

	@Argument(index = 1, name = "rows", required = true, description = "Rows with an aisle")
	int rows;

	@Option(name = "--back-row", description = "Seats in a back row without an aisle")
	int backRowSeats;

	@Option(name = "--name", description = "Template name (default: type and seat count)")
	String name;

	@Override
	protected void run() throws FleetException {
		SeatLayout layout = fleet.createSeatLayout(Parse.enumValue(LayoutType.class, type), name, rows, backRowSeats);
		ok("Seat layout #" + layout.getLayoutId() + " '" + layout.getName() + "' created: " + layout.getTotalSeats()
				+ " seats");
	}
}

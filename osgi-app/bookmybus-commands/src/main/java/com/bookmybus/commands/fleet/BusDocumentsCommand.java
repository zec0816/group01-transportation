package com.bookmybus.commands.fleet;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.dto.ComplianceDTO;
import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.Bus;

@Service
@Command(scope = "fleet", name = "bus-documents", description = "Record road tax, permit or service dates of a bus")
public class BusDocumentsCommand extends FleetCommand {

	@Argument(index = 0, name = "busId", required = true)
	Long busId;

	@Option(name = "--road-tax", description = "Road tax expiry date")
	String roadTax;

	@Option(name = "--permit", description = "Operating permit expiry date")
	String permit;

	@Option(name = "--next-service", description = "Next service due date")
	String nextService;

	@Override
	protected void run() throws FleetException {
		Bus bus = fleet.recordCompliance(busId,
				new ComplianceDTO(Parse.date(roadTax), Parse.date(permit), Parse.date(nextService)));
		ok("Documents of " + bus.getPlateNumber() + " updated");
		printBuses(List.of(bus));
	}
}

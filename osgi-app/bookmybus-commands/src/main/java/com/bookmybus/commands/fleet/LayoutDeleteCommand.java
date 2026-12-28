package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "layout-delete", description = "Delete a seat layout no bus uses")
public class LayoutDeleteCommand extends FleetCommand {

	@Argument(index = 0, name = "layoutId", required = true)
	Long layoutId;

	@Override
	protected void run() throws FleetException {
		fleet.deleteSeatLayout(layoutId);
		ok("Seat layout #" + layoutId + " deleted");
	}
}

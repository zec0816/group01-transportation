package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FleetException;

@Service
@Command(scope = "fleet", name = "layout-map", description = "Draw the seat map of a layout")
public class LayoutMapCommand extends FleetCommand {

	@Argument(index = 0, name = "layoutId", required = true)
	Long layoutId;

	@Override
	protected void run() throws FleetException {
		printSeatMap(fleet.getSeatMap(layoutId));
	}
}

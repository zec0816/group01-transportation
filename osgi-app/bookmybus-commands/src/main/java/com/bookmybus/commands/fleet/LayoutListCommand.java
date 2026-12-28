package com.bookmybus.commands.fleet;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.exception.FleetException;
import com.bookmybus.api.model.SeatLayout;

@Service
@Command(scope = "fleet", name = "layout-list", description = "List seat layout templates")
public class LayoutListCommand extends FleetCommand {

	@Override
	protected void run() throws FleetException {
		ShellTable table = new ShellTable().forceAscii();
		table.column("ID");
		table.column("Name");
		table.column("Type");
		table.column("Rows");
		table.column("Back row");
		table.column("Total seats");
		for (SeatLayout l : fleet.listSeatLayouts()) {
			table.addRow().addContent(l.getLayoutId(), l.getName(), l.getLayoutType().getLabel(), l.getRowCount(),
					l.getBackRowSeats(), l.getTotalSeats());
		}
		table.print(out);
	}
}

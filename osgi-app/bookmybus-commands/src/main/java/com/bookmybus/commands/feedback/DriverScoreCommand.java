package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;

@Service
@Command(scope = "feedback", name = "driver-score", description = "Show one driver's performance score, or rank every driver")
public class DriverScoreCommand extends FeedbackCommand {

	@Argument(index = 0, name = "driverId", required = false, description = "Leave out to rank every driver")
	Long driverId;

	@Override
	protected void run() throws FeedbackException {
		printScores(driverId == null ? feedback.rankDrivers() : List.of(feedback.getDriverScore(driverId)));
	}
}

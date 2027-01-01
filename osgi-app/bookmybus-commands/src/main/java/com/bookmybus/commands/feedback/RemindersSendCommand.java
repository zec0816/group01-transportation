package com.bookmybus.commands.feedback;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;

@Service
@Command(scope = "feedback", name = "reminders-send", description = "Send trip reminders that are due now, without waiting for the scheduled job")
public class RemindersSendCommand extends FeedbackCommand {

	@Override
	protected void run() throws FeedbackException {
		ok(feedback.sendDueReminders() + " reminder(s) sent");
	}
}

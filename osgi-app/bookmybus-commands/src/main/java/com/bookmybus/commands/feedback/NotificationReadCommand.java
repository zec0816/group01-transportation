package com.bookmybus.commands.feedback;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;

@Service
@Command(scope = "feedback", name = "notification-read", description = "Mark one notification as read, or all of them")
public class NotificationReadCommand extends FeedbackCommand {

	@Argument(index = 0, name = "userId", required = true)
	Long userId;

	@Argument(index = 1, name = "notificationId", required = false, description = "Leave out to mark all")
	Long notificationId;

	@Override
	protected void run() throws FeedbackException {
		ok(feedback.markRead(userId, notificationId) + " notification(s) marked as read");
	}
}

package com.bookmybus.commands.feedback;

import java.util.List;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.apache.karaf.shell.support.table.ShellTable;

import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.Notification;

@Service
@Command(scope = "feedback", name = "notifications", description = "Open a user's notification centre")
public class NotificationsCommand extends FeedbackCommand {

	@Option(name = "--unread", description = "Only unread notifications")
	boolean unread;

	@Argument(index = 0, name = "userId", required = true)
	Long userId;

	@Override
	protected void run() throws FeedbackException {
		List<Notification> notifications = feedback.listNotifications(userId, unread);
		if (notifications.isEmpty()) {
			out.println("No notifications.");
			return;
		}
		ShellTable table = table("ID", "Type", "Message", "Sent", "Read");
		for (Notification n : notifications) {
			table.addRow().addContent(n.notificationId(), n.type(), n.message(), dateTime(n.createdAt()),
					n.isRead() ? "yes" : "NEW");
		}
		table.print(out);
	}
}

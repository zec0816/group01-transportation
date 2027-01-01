package com.masai.service;

import java.util.List;

import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Notification;
import com.masai.model.NotificationType;

/** Module 5 - PROVIDED interface: the notification centre (UC-29). */
public interface NotificationService {

	/** Puts a message in the user's notification centre. Email/SMS delivery is simulated in the log. */
	void send(Integer userId, NotificationType type, String message);

	/** The passenger's own notifications, newest first. */
	List<Notification> myNotifications(boolean unreadOnly, String key) throws UserException;

	Notification markRead(Integer notificationId, String key) throws FeedbackException, UserException;

	/** Returns how many notifications were marked. */
	int markAllRead(String key) throws UserException;

	/** Reminds the passengers of trips departing soon, once per trip. Returns how many were sent. */
	int sendDueReminders();

	/** Staff can run the reminder job by hand. */
	int sendDueReminders(String key) throws UserException;
}

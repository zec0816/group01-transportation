package com.bookmybus.api.service;

import com.bookmybus.api.model.NotificationType;

/**
 * Notification and feedback service, provided by Module 5 (bundle bookmybus-feedback).
 *
 * Only the method Module 2 needs is declared here; Module 5 adds the rest of its
 * interface (feedback, complaints, reminders, dashboard). Module 2 binds to it as an
 * optional, dynamic reference: trips can be delayed or cancelled while Module 5 is
 * not installed, and notifications start as soon as it is.
 */
public interface FeedbackService {

	void notify(Long userId, NotificationType type, String msg);
}

package com.masai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Module 5 - sends trip reminders in the background, every 15 minutes by default. */
@Component
public class TripReminderJob {

	private static final Logger log = LoggerFactory.getLogger(TripReminderJob.class);

	private final NotificationService notificationService;

	public TripReminderJob(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@Scheduled(initialDelayString = "PT1M", fixedDelayString = "${bookmybus.feedback.reminder-check-interval:PT15M}")
	public void run() {
		int sent = notificationService.sendDueReminders();
		if (sent > 0) {
			log.info("Trip reminder job sent {} reminder(s)", sent);
		}
	}
}

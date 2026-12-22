package com.masai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Module 2 - externalised settings, bound from application.properties
 * (prefix bookmybus.scheduling). Changing a rule needs no code change.
 */
@ConfigurationProperties(prefix = "bookmybus.scheduling")
public class SchedulingProperties {

	/** Minimum gap between two trips of the same bus or driver. */
	private int turnaroundBufferMinutes = 30;

	/** Days between routine services. */
	private int serviceIntervalDays = 90;

	/** Default look-ahead window for expiry alerts. */
	private int alertWindowDays = 30;

	/** Largest range (in days) the timetable generator accepts in one run. */
	private int maxGenerationDays = 92;

	/** Log simulated passenger notifications on delay/cancel. */
	private boolean simulatedNotifications = true;

	public int getTurnaroundBufferMinutes() {
		return turnaroundBufferMinutes;
	}

	public void setTurnaroundBufferMinutes(int turnaroundBufferMinutes) {
		this.turnaroundBufferMinutes = turnaroundBufferMinutes;
	}

	public int getServiceIntervalDays() {
		return serviceIntervalDays;
	}

	public void setServiceIntervalDays(int serviceIntervalDays) {
		this.serviceIntervalDays = serviceIntervalDays;
	}

	public int getAlertWindowDays() {
		return alertWindowDays;
	}

	public void setAlertWindowDays(int alertWindowDays) {
		this.alertWindowDays = alertWindowDays;
	}

	public int getMaxGenerationDays() {
		return maxGenerationDays;
	}

	public void setMaxGenerationDays(int maxGenerationDays) {
		this.maxGenerationDays = maxGenerationDays;
	}

	public boolean isSimulatedNotifications() {
		return simulatedNotifications;
	}

	public void setSimulatedNotifications(boolean simulatedNotifications) {
		this.simulatedNotifications = simulatedNotifications;
	}
}

package com.bookmybus.fleet.internal;

import java.time.Clock;

/**
 * Scheduling settings, taken from the OSGi configuration (PID com.bookmybus.fleet).
 * The clock fixes "now" in Malaysian time (and lets tests freeze it).
 */
public record Settings(int turnaroundBufferMinutes, int serviceIntervalDays, int alertWindowDays,
		int maxGenerationDays, Clock clock) {
}

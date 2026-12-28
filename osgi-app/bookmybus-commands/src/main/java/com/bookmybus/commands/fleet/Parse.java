package com.bookmybus.commands.fleet;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Turns command-line text into values. Dates: 2026-12-30, today, tomorrow or +3
 * (days from today). Date-times: "2026-12-30 08:00", 2026-12-30T08:00 or "tomorrow 08:00".
 */
final class Parse {

	private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");

	private Parse() {
	}

	static LocalDate date(String text) {
		if (text == null) {
			return null;
		}
		String t = text.trim().toLowerCase(Locale.ROOT);
		LocalDate today = LocalDate.now(MALAYSIA);
		if (t.equals("today")) {
			return today;
		}
		if (t.equals("tomorrow")) {
			return today.plusDays(1);
		}
		if (t.matches("[+-]\\d+")) {
			return today.plusDays(Long.parseLong(t));
		}
		try {
			return LocalDate.parse(t);
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("'" + text + "' is not a date; use yyyy-MM-dd, today, tomorrow or +N");
		}
	}

	static LocalDateTime dateTime(String text) {
		if (text == null) {
			return null;
		}
		String[] parts = text.trim().split("[ T]");
		if (parts.length != 2) {
			throw new IllegalArgumentException("'" + text + "' is not a date and time; use \"yyyy-MM-dd HH:mm\"");
		}
		return LocalDateTime.of(date(parts[0]), time(parts[1]));
	}

	static LocalTime time(String text) {
		try {
			return LocalTime.parse(text.trim().length() == 4 ? "0" + text.trim() : text.trim());
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("'" + text + "' is not a time; use HH:mm, e.g. 08:00");
		}
	}

	/** MON,WED,FRI or MON-FRI or DAILY / WEEKDAYS / WEEKENDS. */
	static Set<DayOfWeek> days(String text) {
		String t = text.trim().toUpperCase(Locale.ROOT);
		switch (t) {
		case "DAILY":
			return EnumSet.allOf(DayOfWeek.class);
		case "WEEKDAYS":
			return EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
		case "WEEKENDS":
			return EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
		default:
			break;
		}
		Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
		for (String part : t.split(",")) {
			String[] range = part.trim().split("-");
			if (range.length == 2) {
				days.addAll(EnumSet.range(day(range[0]), day(range[1])));
			} else {
				days.add(day(range[0]));
			}
		}
		return days;
	}

	private static DayOfWeek day(String text) {
		String t = text.trim();
		for (DayOfWeek d : DayOfWeek.values()) {
			if (t.length() >= 3 && d.name().startsWith(t)) {
				return d;
			}
		}
		throw new IllegalArgumentException("'" + text + "' is not a weekday; use MON, TUE, WED, THU, FRI, SAT, SUN");
	}

	static <E extends Enum<E>> E enumValue(Class<E> type, String text) {
		if (text == null) {
			return null;
		}
		String t = text.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
		for (E value : type.getEnumConstants()) {
			if (value.name().equals(t)) {
				return value;
			}
		}
		throw new IllegalArgumentException("'" + text + "' is not one of " + java.util.Arrays.toString(type.getEnumConstants()));
	}

	static BigDecimal money(String text) {
		if (text == null) {
			return null;
		}
		try {
			return new BigDecimal(text.trim());
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("'" + text + "' is not an amount, e.g. 350.00");
		}
	}
}

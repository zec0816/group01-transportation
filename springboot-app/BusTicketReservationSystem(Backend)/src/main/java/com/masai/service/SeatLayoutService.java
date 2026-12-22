package com.masai.service;

import java.util.List;

import com.masai.dto.SeatMap;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.SeatLayout;

/** Module 2 - PROVIDED interface: seat layout templates (2+1 VIP, 2+2 standard) and seat maps. */
public interface SeatLayoutService {

	SeatLayout createLayout(SeatLayout layout, String key) throws SchedulingException, UserException;

	List<SeatLayout> viewAllLayouts(String key) throws UserException;

	SeatLayout viewLayout(Integer layoutId, String key) throws SchedulingException, UserException;

	SeatLayout deleteLayout(Integer layoutId, String key) throws SchedulingException, UserException;

	SeatMap seatMap(Integer layoutId, String key) throws SchedulingException, UserException;

	/** Seat map of a layout without an access check; used by other services (e.g. trip seat map). */
	SeatMap buildSeatMap(SeatLayout layout);
}

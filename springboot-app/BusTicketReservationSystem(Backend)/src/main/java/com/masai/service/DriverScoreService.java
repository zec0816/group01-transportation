package com.masai.service;

import java.util.List;

import com.masai.dto.DriverScore;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;

/** Module 5 - PROVIDED interface: driver performance (UC-26). */
public interface DriverScoreService {

	DriverScore getScore(Integer driverId, String key) throws FeedbackException, UserException;

	/** Every driver, best score first; drivers without a score come last. */
	List<DriverScore> rankDrivers(String key) throws UserException;
}

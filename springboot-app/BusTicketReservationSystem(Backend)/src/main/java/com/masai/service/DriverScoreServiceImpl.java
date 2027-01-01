package com.masai.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.config.FeedbackProperties;
import com.masai.dto.DriverScore;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.Driver;
import com.masai.repository.DriverRepo;
import com.masai.repository.FeedbackDao;
import com.masai.repository.TripRepo;

@Service
@Transactional(readOnly = true)
public class DriverScoreServiceImpl implements DriverScoreService {

	private final DriverRepo driverRepo;
	private final TripRepo tripRepo;
	private final FeedbackDao feedbackDao;
	private final ScoreRules scoreRules;
	private final AccessGuard accessGuard;
	private final FeedbackProperties properties;
	private final Clock clock;

	public DriverScoreServiceImpl(DriverRepo driverRepo, TripRepo tripRepo, FeedbackDao feedbackDao,
			ScoreRules scoreRules, AccessGuard accessGuard, FeedbackProperties properties, Clock clock) {
		this.driverRepo = driverRepo;
		this.tripRepo = tripRepo;
		this.feedbackDao = feedbackDao;
		this.scoreRules = scoreRules;
		this.accessGuard = accessGuard;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public DriverScore getScore(Integer driverId, String key) throws FeedbackException, UserException {
		accessGuard.requireStaff(key, "view driver performance");
		return score(driverRepo.findById(driverId)
				.orElseThrow(() -> new FeedbackException("Driver with id " + driverId + " does not exist")));
	}

	@Override
	public List<DriverScore> rankDrivers(String key) throws UserException {
		accessGuard.requireStaff(key, "view driver performance");
		return driverRepo.findAll().stream().map(this::score)
				.sorted(Comparator.comparing(DriverScore::score, Comparator.nullsLast(Comparator.reverseOrder()))
						.thenComparing(DriverScore::driverName))
				.toList();
	}

	private DriverScore score(Driver driver) {
		LocalDate today = LocalDate.now(clock);
		LocalDateTime since = today.minusDays(properties.getScoreWindowDays()).atStartOfDay();
		Integer id = driver.getDriverId();
		return scoreRules.score(driver, feedbackDao.countByDriver_DriverIdAndCreatedAtGreaterThanEqual(id, since),
				feedbackDao.averageDriverRating(id, since),
				tripRepo.findByDriver_DriverIdAndDepartureTimeBetweenOrderByDepartureTime(id, since,
						today.plusDays(1).atStartOfDay()));
	}
}

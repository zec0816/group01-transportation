package com.masai.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.exception.DriverException;
import com.masai.exception.UserException;
import com.masai.model.Driver;
import com.masai.model.DriverStatus;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.repository.DriverRepo;
import com.masai.repository.TimetableRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional
public class DriverServiceImpl implements DriverService {

	private final DriverRepo driverRepo;
	private final TripRepo tripRepo;
	private final TimetableRepo timetableRepo;
	private final TripAssignmentValidator assignmentValidator;
	private final AccessGuard accessGuard;
	private final Clock clock;

	public DriverServiceImpl(DriverRepo driverRepo, TripRepo tripRepo, TimetableRepo timetableRepo,
			TripAssignmentValidator assignmentValidator, AccessGuard accessGuard, Clock clock) {
		this.driverRepo = driverRepo;
		this.tripRepo = tripRepo;
		this.timetableRepo = timetableRepo;
		this.assignmentValidator = assignmentValidator;
		this.accessGuard = accessGuard;
		this.clock = clock;
	}

	@Override
	public Driver addDriver(Driver driver, String key) throws DriverException, UserException {
		accessGuard.requireStaff(key, "add drivers");
		String licence = normaliseLicence(driver.getLicenceNumber());
		if (driverRepo.findByLicenceNumberIgnoreCase(licence).isPresent()) {
			throw new DriverException("A driver with licence number " + licence + " already exists");
		}
		driver.setDriverId(null);
		driver.setLicenceNumber(licence);
		driver.setFullName(driver.getFullName().trim());
		if (driver.getStatus() == null) {
			driver.setStatus(DriverStatus.ACTIVE);
		}
		return driverRepo.save(driver);
	}

	@Override
	public Driver updateDriver(Integer driverId, Driver driver, String key) throws DriverException, UserException {
		accessGuard.requireStaff(key, "update drivers");
		Driver existing = find(driverId);

		if (driver.getLicenceNumber() != null) {
			String licence = normaliseLicence(driver.getLicenceNumber());
			boolean takenByOther = driverRepo.findByLicenceNumberIgnoreCase(licence)
					.filter(other -> !other.getDriverId().equals(driverId)).isPresent();
			if (takenByOther) {
				throw new DriverException("Licence number " + licence + " belongs to another driver");
			}
			existing.setLicenceNumber(licence);
		}
		if (driver.getFullName() != null && !driver.getFullName().isBlank()) {
			existing.setFullName(driver.getFullName().trim());
		}
		if (driver.getLicenceExpiry() != null) {
			existing.setLicenceExpiry(driver.getLicenceExpiry());
		}
		if (driver.getPhone() != null) {
			if (!driver.getPhone().matches("^01\\d{8,9}$")) {
				throw new DriverException("Phone must be a Malaysian mobile number, e.g. 0123456789");
			}
			existing.setPhone(driver.getPhone());
		}
		if (driver.getStatus() != null) {
			existing.setStatus(driver.getStatus());
		}
		return driverRepo.save(existing);
	}

	@Override
	public Driver deleteDriver(Integer driverId, String key) throws DriverException, UserException {
		accessGuard.requireStaff(key, "delete drivers");
		Driver driver = find(driverId);
		if (tripRepo.existsByDriver_DriverId(driverId) || timetableRepo.existsByDriver_DriverId(driverId)) {
			throw new DriverException("Cannot delete driver " + driverId
					+ ": the driver has trips or timetables on record. Set status to INACTIVE instead");
		}
		driverRepo.delete(driver);
		return driver;
	}

	@Override
	@Transactional(readOnly = true)
	public Driver viewDriver(Integer driverId, String key) throws DriverException, UserException {
		accessGuard.requireStaff(key, "view drivers");
		return find(driverId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Driver> viewAllDrivers(String key) throws UserException {
		accessGuard.requireStaff(key, "view drivers");
		return driverRepo.findAll();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Driver> availableDrivers(LocalDateTime from, LocalDateTime to, String key)
			throws DriverException, UserException {
		accessGuard.requireStaff(key, "view driver availability");
		if (!to.isAfter(from)) {
			throw new DriverException("'to' must be after 'from'");
		}
		return driverRepo.findByStatus(DriverStatus.ACTIVE).stream()
				.filter(d -> assignmentValidator.driverProblems(d, from, to, null).isEmpty())
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Trip> driverSchedule(Integer driverId, LocalDateTime from, LocalDateTime to, String key)
			throws DriverException, UserException {
		accessGuard.requireStaff(key, "view driver schedules");
		find(driverId);
		LocalDateTime start = from != null ? from : LocalDateTime.now(clock);
		LocalDateTime end = to != null ? to : start.plusDays(7);
		return tripRepo.findByDriver_DriverIdAndDepartureTimeBetweenOrderByDepartureTime(driverId, start, end)
				.stream().filter(t -> t.getStatus() != TripStatus.CANCELLED).toList();
	}

	private Driver find(Integer driverId) throws DriverException {
		return driverRepo.findById(driverId)
				.orElseThrow(() -> new DriverException("Driver with id " + driverId + " does not exist"));
	}

	private static String normaliseLicence(String licence) throws DriverException {
		if (licence == null || licence.isBlank()) {
			throw new DriverException("Licence number is mandatory");
		}
		return licence.replaceAll("\\s+", "").toUpperCase();
	}
}

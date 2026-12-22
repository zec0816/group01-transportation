package com.masai.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.config.SchedulingProperties;
import com.masai.dto.BusDocumentsRequest;
import com.masai.dto.ComplianceReport;
import com.masai.dto.FleetAlert;
import com.masai.dto.MaintenanceCompletion;
import com.masai.dto.MaintenanceRequest;
import com.masai.dto.MaintenanceResponse;
import com.masai.dto.TripAtRisk;
import com.masai.exception.BusException;
import com.masai.exception.DriverException;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.Bus;
import com.masai.model.BusStatus;
import com.masai.model.Driver;
import com.masai.model.DriverStatus;
import com.masai.model.MaintenanceRecord;
import com.masai.model.MaintenanceType;
import com.masai.model.Trip;
import com.masai.model.TripStatus;
import com.masai.repository.BusDao;
import com.masai.repository.DriverRepo;
import com.masai.repository.MaintenanceRecordRepo;
import com.masai.repository.TripRepo;

@Service
@Transactional
public class FleetComplianceServiceImpl implements FleetComplianceService {

	private final BusDao busDao;
	private final DriverRepo driverRepo;
	private final MaintenanceRecordRepo maintenanceRepo;
	private final TripRepo tripRepo;
	private final AccessGuard accessGuard;
	private final SchedulingProperties properties;
	private final Clock clock;

	public FleetComplianceServiceImpl(BusDao busDao, DriverRepo driverRepo, MaintenanceRecordRepo maintenanceRepo,
			TripRepo tripRepo, AccessGuard accessGuard, SchedulingProperties properties, Clock clock) {
		this.busDao = busDao;
		this.driverRepo = driverRepo;
		this.maintenanceRepo = maintenanceRepo;
		this.tripRepo = tripRepo;
		this.accessGuard = accessGuard;
		this.properties = properties;
		this.clock = clock;
	}

	// ---------------- rules ----------------

	@Override
	@Transactional(readOnly = true)
	public List<String> busIssues(Bus bus, LocalDate date) {
		List<String> issues = new ArrayList<>();
		String plate = label(bus);

		if (bus.getStatus() == BusStatus.RETIRED) {
			issues.add("Bus " + plate + " is retired");
		}
		if (bus.getRoadTaxExpiry() == null) {
			issues.add("Bus " + plate + " has no road tax expiry on record");
		} else if (bus.getRoadTaxExpiry().isBefore(date)) {
			issues.add("Bus " + plate + " road tax expired on " + bus.getRoadTaxExpiry());
		}
		if (bus.getPermitExpiry() == null) {
			issues.add("Bus " + plate + " has no operating permit expiry on record");
		} else if (bus.getPermitExpiry().isBefore(date)) {
			issues.add("Bus " + plate + " operating permit expired on " + bus.getPermitExpiry());
		}
		if (bus.getNextServiceDue() != null && bus.getNextServiceDue().isBefore(date)) {
			issues.add("Bus " + plate + " service was due on " + bus.getNextServiceDue());
		}
		if (bus.getBusId() != null) {
			for (MaintenanceRecord record : maintenanceRepo.findByBus_BusIdOrderByStartDateDesc(bus.getBusId())) {
				if (record.blocks(date)) {
					issues.add("Bus " + plate + " is in maintenance (" + record.getMaintenanceType() + ", record #"
							+ record.getRecordId() + ") on " + date);
				}
			}
		}
		return issues;
	}

	@Override
	public List<String> driverIssues(Driver driver, LocalDate date) {
		List<String> issues = new ArrayList<>();
		if (driver.getStatus() != DriverStatus.ACTIVE) {
			issues.add("Driver " + driver.getFullName() + " is " + driver.getStatus());
		}
		if (driver.getLicenceExpiry() == null) {
			issues.add("Driver " + driver.getFullName() + " has no licence expiry on record");
		} else if (driver.getLicenceExpiry().isBefore(date)) {
			issues.add("Driver " + driver.getFullName() + " licence expired on " + driver.getLicenceExpiry());
		}
		return issues;
	}

	// ---------------- compliance reports ----------------

	@Override
	@Transactional(readOnly = true)
	public ComplianceReport checkBus(Integer busId, LocalDate date, String key) throws BusException, UserException {
		accessGuard.requireStaff(key, "check bus compliance");
		Bus bus = findBus(busId);
		LocalDate day = date != null ? date : today();
		List<String> issues = busIssues(bus, day);
		return new ComplianceReport("BUS", busId, label(bus), day, issues.isEmpty(), issues);
	}

	@Override
	@Transactional(readOnly = true)
	public ComplianceReport checkDriver(Integer driverId, LocalDate date, String key)
			throws DriverException, UserException {
		accessGuard.requireStaff(key, "check driver compliance");
		Driver driver = driverRepo.findById(driverId)
				.orElseThrow(() -> new DriverException("Driver with id " + driverId + " does not exist"));
		LocalDate day = date != null ? date : today();
		List<String> issues = driverIssues(driver, day);
		return new ComplianceReport("DRIVER", driverId, driver.getFullName(), day, issues.isEmpty(), issues);
	}

	// ---------------- documents ----------------

	@Override
	public Bus updateDocuments(Integer busId, BusDocumentsRequest request, String key)
			throws BusException, UserException {
		accessGuard.requireStaff(key, "update bus documents");
		Bus bus = findBus(busId);
		if (request.roadTaxExpiry() != null) {
			bus.setRoadTaxExpiry(request.roadTaxExpiry());
		}
		if (request.permitExpiry() != null) {
			bus.setPermitExpiry(request.permitExpiry());
		}
		if (request.nextServiceDue() != null) {
			bus.setNextServiceDue(request.nextServiceDue());
		}
		return busDao.save(bus);
	}

	// ---------------- maintenance ----------------

	@Override
	public MaintenanceResponse startMaintenance(MaintenanceRequest request, String key)
			throws BusException, SchedulingException, UserException {
		accessGuard.requireStaff(key, "record maintenance");
		Bus bus = findBus(request.busId());
		if (request.expectedEndDate() != null && request.expectedEndDate().isBefore(request.startDate())) {
			throw new SchedulingException("expectedEndDate cannot be before startDate");
		}

		MaintenanceRecord record = new MaintenanceRecord();
		record.setBus(bus);
		record.setMaintenanceType(request.maintenanceType());
		record.setDescription(request.description());
		record.setStartDate(request.startDate());
		record.setExpectedEndDate(request.expectedEndDate());
		MaintenanceRecord saved = maintenanceRepo.save(record);

		// tell the operator which upcoming trips lost their bus
		List<TripAtRisk> affected = tripRepo
				.findByBus_BusIdAndStatusInAndDepartureTimeAfterOrderByDepartureTime(bus.getBusId(),
						TripStatus.UPCOMING, LocalDateTime.now(clock))
				.stream()
				.filter(t -> saved.blocks(t.getDepartureTime().toLocalDate())
						|| saved.blocks(t.getArrivalTime().toLocalDate()))
				.map(t -> toTripAtRisk(t, List.of("Bus " + label(bus) + " is in maintenance (record #"
						+ saved.getRecordId() + "); assign another bus")))
				.toList();
		return new MaintenanceResponse(saved, affected);
	}

	@Override
	public MaintenanceRecord completeMaintenance(Integer recordId, MaintenanceCompletion completion, String key)
			throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "complete maintenance");
		MaintenanceRecord record = maintenanceRepo.findById(recordId)
				.orElseThrow(() -> new SchedulingException("Maintenance record " + recordId + " does not exist"));
		if (!record.isOpen()) {
			throw new SchedulingException("Maintenance record " + recordId + " was already completed on "
					+ record.getCompletedDate());
		}
		MaintenanceCompletion body = completion != null ? completion : new MaintenanceCompletion(null, null, null);
		LocalDate completedDate = body.completedDate() != null ? body.completedDate() : today();
		if (completedDate.isBefore(record.getStartDate())) {
			throw new SchedulingException("completedDate cannot be before the start date " + record.getStartDate());
		}
		record.setCompletedDate(completedDate);
		record.setCost(body.cost());

		Bus bus = record.getBus();
		if (record.getMaintenanceType() == MaintenanceType.ROUTINE_SERVICE) {
			bus.setLastServiceDate(completedDate);
			bus.setNextServiceDue(body.nextServiceDue() != null ? body.nextServiceDue()
					: completedDate.plusDays(properties.getServiceIntervalDays()));
		} else if (body.nextServiceDue() != null) {
			bus.setNextServiceDue(body.nextServiceDue());
		}
		busDao.save(bus);
		return maintenanceRepo.save(record);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MaintenanceRecord> maintenanceHistory(Integer busId, String key) throws BusException, UserException {
		accessGuard.requireStaff(key, "view maintenance history");
		findBus(busId);
		return maintenanceRepo.findByBus_BusIdOrderByStartDateDesc(busId);
	}

	// ---------------- alerts ----------------

	@Override
	@Transactional(readOnly = true)
	public List<FleetAlert> alerts(Integer withinDays, String key) throws UserException {
		accessGuard.requireStaff(key, "view fleet alerts");
		int window = withinDays != null && withinDays >= 0 ? withinDays : properties.getAlertWindowDays();
		LocalDate today = today();
		LocalDate limit = today.plusDays(window);
		List<FleetAlert> alerts = new ArrayList<>();

		for (Bus bus : busDao.findAll()) {
			if (bus.getStatus() == BusStatus.RETIRED) {
				continue;
			}
			addAlert(alerts, "BUS", bus.getBusId(), label(bus), "ROAD_TAX", bus.getRoadTaxExpiry(), today, limit);
			addAlert(alerts, "BUS", bus.getBusId(), label(bus), "PERMIT", bus.getPermitExpiry(), today, limit);
			addAlert(alerts, "BUS", bus.getBusId(), label(bus), "SERVICE", bus.getNextServiceDue(), today, limit);
		}
		for (Driver driver : driverRepo.findByStatus(DriverStatus.ACTIVE)) {
			addAlert(alerts, "DRIVER", driver.getDriverId(), driver.getFullName(), "LICENCE",
					driver.getLicenceExpiry(), today, limit);
		}
		alerts.sort(Comparator.comparing(FleetAlert::dueDate));
		return alerts;
	}

	private static void addAlert(List<FleetAlert> alerts, String subject, Integer id, String name, String item,
			LocalDate due, LocalDate today, LocalDate limit) {
		if (due == null || due.isAfter(limit)) {
			return;
		}
		long daysLeft = ChronoUnit.DAYS.between(today, due);
		alerts.add(new FleetAlert(subject, id, name, item, due, daysLeft, due.isBefore(today) ? "EXPIRED" : "DUE_SOON"));
	}

	// ---------------- helpers ----------------

	static TripAtRisk toTripAtRisk(Trip t, List<String> issues) {
		return new TripAtRisk(t.getTripId(), t.getDepartureTime(),
				t.getRoute().getRouteFrom() + " -> " + t.getRoute().getRouteTo(), t.getBus().getBusId(),
				t.getBus().getPlateNumber(), t.getDriver().getDriverId(), t.getDriver().getFullName(), issues);
	}

	private Bus findBus(Integer busId) throws BusException {
		return busDao.findById(busId).orElseThrow(() -> new BusException("Bus with id " + busId + " does not exist"));
	}

	private LocalDate today() {
		return LocalDate.now(clock);
	}

	private static String label(Bus bus) {
		return bus.getPlateNumber() != null ? bus.getPlateNumber() : "#" + bus.getBusId();
	}
}

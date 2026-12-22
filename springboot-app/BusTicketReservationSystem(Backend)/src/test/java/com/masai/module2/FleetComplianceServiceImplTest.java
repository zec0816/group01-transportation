package com.masai.module2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.masai.config.SchedulingProperties;
import com.masai.dto.MaintenanceCompletion;
import com.masai.model.Bus;
import com.masai.model.BusStatus;
import com.masai.model.Driver;
import com.masai.model.DriverStatus;
import com.masai.model.MaintenanceRecord;
import com.masai.model.MaintenanceType;
import com.masai.repository.BusDao;
import com.masai.repository.DriverRepo;
import com.masai.repository.MaintenanceRecordRepo;
import com.masai.repository.TripRepo;
import com.masai.service.AccessGuard;
import com.masai.service.FleetComplianceServiceImpl;

/**
 * Module 2 unit tests - maintenance, road tax and permit tracking that blocks due buses.
 * Repositories are mocked and the clock is fixed, so each rule is tested in isolation.
 */
class FleetComplianceServiceImplTest {

	private static final LocalDate TODAY = LocalDate.of(2027, 1, 4);

	private final BusDao busDao = mock(BusDao.class);
	private final DriverRepo driverRepo = mock(DriverRepo.class);
	private final MaintenanceRecordRepo maintenanceRepo = mock(MaintenanceRecordRepo.class);
	private final SchedulingProperties properties = new SchedulingProperties();
	private FleetComplianceServiceImpl service;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.of("Asia/Kuala_Lumpur")).toInstant(),
				ZoneId.of("Asia/Kuala_Lumpur"));
		service = new FleetComplianceServiceImpl(busDao, driverRepo, maintenanceRepo, mock(TripRepo.class),
				mock(AccessGuard.class), properties, clock);
		when(maintenanceRepo.findByBus_BusIdOrderByStartDateDesc(any())).thenReturn(List.of());
		when(busDao.save(any())).thenAnswer(inv -> inv.getArgument(0));
		when(maintenanceRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
	}

	private Bus compliantBus() {
		Bus bus = new Bus();
		bus.setBusId(1);
		bus.setPlateNumber("WXY1234");
		bus.setRoadTaxExpiry(TODAY.plusMonths(6));
		bus.setPermitExpiry(TODAY.plusMonths(6));
		bus.setNextServiceDue(TODAY.plusMonths(1));
		return bus;
	}

	@Test
	@DisplayName("A bus with valid documents and no maintenance may operate")
	void compliantBusHasNoIssues() {
		assertThat(service.busIssues(compliantBus(), TODAY.plusDays(3))).isEmpty();
	}

	@Test
	@DisplayName("Expired road tax blocks the bus from the day after expiry")
	void expiredRoadTaxBlocks() {
		Bus bus = compliantBus();
		bus.setRoadTaxExpiry(TODAY.plusDays(2));

		assertThat(service.busIssues(bus, TODAY.plusDays(2))).isEmpty(); // still valid on the expiry day
		assertThat(service.busIssues(bus, TODAY.plusDays(3))).singleElement().asString().contains("road tax expired");
	}

	@Test
	@DisplayName("Missing permit, overdue service and retired status are all reported together")
	void everyIssueIsReported() {
		Bus bus = compliantBus();
		bus.setPermitExpiry(null);
		bus.setNextServiceDue(TODAY.minusDays(1));
		bus.setStatus(BusStatus.RETIRED);

		assertThat(service.busIssues(bus, TODAY)).hasSize(3)
				.anyMatch(s -> s.contains("retired"))
				.anyMatch(s -> s.contains("no operating permit"))
				.anyMatch(s -> s.contains("service was due"));
	}

	@Test
	@DisplayName("An open maintenance record blocks only the days the bus is in the workshop")
	void maintenanceBlocksItsDays() {
		Bus bus = compliantBus();
		MaintenanceRecord record = new MaintenanceRecord();
		record.setRecordId(7);
		record.setBus(bus);
		record.setMaintenanceType(MaintenanceType.REPAIR);
		record.setStartDate(TODAY.plusDays(1));
		record.setExpectedEndDate(TODAY.plusDays(2));
		when(maintenanceRepo.findByBus_BusIdOrderByStartDateDesc(1)).thenReturn(List.of(record));

		assertThat(service.busIssues(bus, TODAY)).isEmpty();
		assertThat(service.busIssues(bus, TODAY.plusDays(1))).singleElement().asString().contains("maintenance");
		assertThat(service.busIssues(bus, TODAY.plusDays(2))).hasSize(1);
		assertThat(service.busIssues(bus, TODAY.plusDays(3))).isEmpty();
	}

	@Test
	@DisplayName("Driver must be ACTIVE with a licence valid on the trip date")
	void driverRules() {
		Driver driver = new Driver();
		driver.setFullName("Ali");
		driver.setLicenceExpiry(TODAY.plusDays(5));

		assertThat(service.driverIssues(driver, TODAY.plusDays(5))).isEmpty();
		assertThat(service.driverIssues(driver, TODAY.plusDays(6))).singleElement().asString()
				.contains("licence expired");

		driver.setStatus(DriverStatus.ON_LEAVE);
		assertThat(service.driverIssues(driver, TODAY)).singleElement().asString().contains("ON_LEAVE");
	}

	@Test
	@DisplayName("Completing a routine service sets next service due = completion + service interval")
	void completingServiceResetsNextServiceDue() throws Exception {
		Bus bus = compliantBus();
		MaintenanceRecord record = new MaintenanceRecord();
		record.setRecordId(3);
		record.setBus(bus);
		record.setMaintenanceType(MaintenanceType.ROUTINE_SERVICE);
		record.setStartDate(TODAY.minusDays(1));
		when(maintenanceRepo.findById(3)).thenReturn(Optional.of(record));

		MaintenanceRecord done = service.completeMaintenance(3, new MaintenanceCompletion(TODAY, null, null), "k");

		assertThat(done.isOpen()).isFalse();
		assertThat(bus.getLastServiceDate()).isEqualTo(TODAY);
		assertThat(bus.getNextServiceDue()).isEqualTo(TODAY.plusDays(properties.getServiceIntervalDays()));
	}
}

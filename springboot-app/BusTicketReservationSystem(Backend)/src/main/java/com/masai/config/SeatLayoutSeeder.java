package com.masai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.masai.model.SeatLayout;
import com.masai.model.SeatLayoutType;
import com.masai.repository.SeatLayoutRepo;

/**
 * Module 2 - creates the two standard seat layout templates on start-up
 * if they are not in the database yet.
 */
@Component
public class SeatLayoutSeeder implements ApplicationRunner {

	public static final String VIP_TEMPLATE = "VIP 2+1 (27 seats)";
	public static final String STANDARD_TEMPLATE = "Standard 2+2 (44 seats)";

	private static final Logger log = LoggerFactory.getLogger(SeatLayoutSeeder.class);

	private final SeatLayoutRepo seatLayoutRepo;

	public SeatLayoutSeeder(SeatLayoutRepo seatLayoutRepo) {
		this.seatLayoutRepo = seatLayoutRepo;
	}

	@Override
	public void run(ApplicationArguments args) {
		seed(new SeatLayout(VIP_TEMPLATE, SeatLayoutType.VIP_2_1, 9, 0));
		seed(new SeatLayout(STANDARD_TEMPLATE, SeatLayoutType.STANDARD_2_2, 10, 4));
	}

	private void seed(SeatLayout layout) {
		if (seatLayoutRepo.findByNameIgnoreCase(layout.getName()).isEmpty()) {
			seatLayoutRepo.save(layout);
			log.info("Seeded seat layout template '{}'", layout.getName());
		}
	}
}

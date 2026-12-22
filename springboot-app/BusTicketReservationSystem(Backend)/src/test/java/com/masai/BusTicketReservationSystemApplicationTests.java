package com.masai;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test") // in-memory H2, so the build does not need a local MySQL
class BusTicketReservationSystemApplicationTests {

	@Test
	void contextLoads() {
	}

}

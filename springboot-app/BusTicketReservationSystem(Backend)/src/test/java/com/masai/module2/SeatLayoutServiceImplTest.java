package com.masai.module2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.masai.dto.SeatMap;
import com.masai.model.SeatLayout;
import com.masai.model.SeatLayoutType;
import com.masai.repository.BusDao;
import com.masai.repository.SeatLayoutRepo;
import com.masai.service.AccessGuard;
import com.masai.service.SeatLayoutServiceImpl;

/** Module 2 unit tests - seat layout templates (2+1 VIP, 2+2 standard). */
class SeatLayoutServiceImplTest {

	private final SeatLayoutServiceImpl service = new SeatLayoutServiceImpl(mock(SeatLayoutRepo.class),
			mock(BusDao.class), mock(AccessGuard.class));

	@Test
	@DisplayName("VIP 2+1: two seats, aisle, one seat per row")
	void vipLayoutHasAisleAfterTwoSeats() {
		SeatMap map = service.buildSeatMap(new SeatLayout("VIP", SeatLayoutType.VIP_2_1, 9, 0));

		assertThat(map.totalSeats()).isEqualTo(27);
		assertThat(map.seatNumbers()).hasSize(27);
		assertThat(map.rows()).hasSize(9);
		assertThat(map.rows().get(0)).containsExactly("1A", "1B", null, "1C");
		assertThat(map.rows().get(8)).containsExactly("9A", "9B", null, "9C");
	}

	@Test
	@DisplayName("Standard 2+2 with a 4-seat back row without aisle")
	void standardLayoutWithBackRow() {
		SeatMap map = service.buildSeatMap(new SeatLayout("STD", SeatLayoutType.STANDARD_2_2, 10, 4));

		assertThat(map.totalSeats()).isEqualTo(44);
		assertThat(map.seatNumbers()).hasSize(44).doesNotHaveDuplicates();
		assertThat(map.rows().get(0)).containsExactly("1A", "1B", null, "1C", "1D");
		assertThat(map.rows().get(10)).isEqualTo(Arrays.asList("11A", "11B", "11C", "11D"));
	}
}

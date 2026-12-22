package com.masai.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.masai.dto.SeatMap;
import com.masai.exception.SchedulingException;
import com.masai.exception.UserException;
import com.masai.model.SeatLayout;
import com.masai.model.SeatLayoutType;
import com.masai.repository.BusDao;
import com.masai.repository.SeatLayoutRepo;

@Service
@Transactional
public class SeatLayoutServiceImpl implements SeatLayoutService {

	private static final String SEAT_LETTERS = "ABCDEF";

	private final SeatLayoutRepo seatLayoutRepo;
	private final BusDao busDao;
	private final AccessGuard accessGuard;

	public SeatLayoutServiceImpl(SeatLayoutRepo seatLayoutRepo, BusDao busDao, AccessGuard accessGuard) {
		this.seatLayoutRepo = seatLayoutRepo;
		this.busDao = busDao;
		this.accessGuard = accessGuard;
	}

	@Override
	public SeatLayout createLayout(SeatLayout layout, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "create seat layouts");
		if (seatLayoutRepo.findByNameIgnoreCase(layout.getName().trim()).isPresent()) {
			throw new SchedulingException("Seat layout named '" + layout.getName() + "' already exists");
		}
		layout.setLayoutId(null);
		layout.setName(layout.getName().trim());
		if (layout.getBackRowSeats() == null) {
			layout.setBackRowSeats(0);
		}
		return seatLayoutRepo.save(layout);
	}

	@Override
	@Transactional(readOnly = true)
	public List<SeatLayout> viewAllLayouts(String key) throws UserException {
		accessGuard.requireLogin(key, "view seat layouts");
		return seatLayoutRepo.findAll();
	}

	@Override
	@Transactional(readOnly = true)
	public SeatLayout viewLayout(Integer layoutId, String key) throws SchedulingException, UserException {
		accessGuard.requireLogin(key, "view seat layouts");
		return find(layoutId);
	}

	@Override
	public SeatLayout deleteLayout(Integer layoutId, String key) throws SchedulingException, UserException {
		accessGuard.requireStaff(key, "delete seat layouts");
		SeatLayout layout = find(layoutId);
		if (busDao.existsBySeatLayout_LayoutId(layoutId)) {
			throw new SchedulingException("Cannot delete seat layout " + layoutId + ": buses are still using it");
		}
		seatLayoutRepo.delete(layout);
		return layout;
	}

	@Override
	@Transactional(readOnly = true)
	public SeatMap seatMap(Integer layoutId, String key) throws SchedulingException, UserException {
		accessGuard.requireLogin(key, "view seat maps");
		return buildSeatMap(find(layoutId));
	}

	/**
	 * Seat numbers are row number + letter. For a 2+1 layout row 3 is
	 * [3A, 3B, aisle, 3C]; for 2+2 it is [3A, 3B, aisle, 3C, 3D].
	 * The optional back row has no aisle.
	 */
	@Override
	public SeatMap buildSeatMap(SeatLayout layout) {
		SeatLayoutType type = layout.getLayoutType();
		List<List<String>> rows = new ArrayList<>();
		List<String> seatNumbers = new ArrayList<>();

		for (int row = 1; row <= layout.getRowCount(); row++) {
			List<String> seats = new ArrayList<>();
			int letter = 0;
			for (int i = 0; i < type.getLeftSeats(); i++) {
				seats.add(row + String.valueOf(SEAT_LETTERS.charAt(letter++)));
			}
			seats.add(null); // aisle
			for (int i = 0; i < type.getRightSeats(); i++) {
				seats.add(row + String.valueOf(SEAT_LETTERS.charAt(letter++)));
			}
			rows.add(seats);
			seats.stream().filter(s -> s != null).forEach(seatNumbers::add);
		}

		int back = layout.getBackRowSeats() == null ? 0 : layout.getBackRowSeats();
		if (back > 0) {
			int row = layout.getRowCount() + 1;
			List<String> seats = new ArrayList<>();
			for (int i = 0; i < back; i++) {
				seats.add(row + String.valueOf(SEAT_LETTERS.charAt(i)));
			}
			rows.add(seats);
			seatNumbers.addAll(seats);
		}

		return new SeatMap(layout.getLayoutId(), layout.getName(), type.getLabel(), layout.getTotalSeats(), rows,
				seatNumbers);
	}

	private SeatLayout find(Integer layoutId) throws SchedulingException {
		return seatLayoutRepo.findById(layoutId)
				.orElseThrow(() -> new SchedulingException("Seat layout with id " + layoutId + " does not exist"));
	}
}

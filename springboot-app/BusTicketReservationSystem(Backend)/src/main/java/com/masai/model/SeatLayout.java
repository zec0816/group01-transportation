package com.masai.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Module 2 - a reusable seat layout template (e.g. "VIP 2+1, 9 rows").
 * A bus is given one template; its seat count is then taken from the template,
 * and Module 3 uses the generated seat numbers for seat selection.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class SeatLayout {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer layoutId;

	@NotBlank(message = "Layout name is mandatory")
	@Column(unique = true)
	private String name;

	@NotNull(message = "Layout type is mandatory (VIP_2_1 or STANDARD_2_2)")
	@Enumerated(EnumType.STRING)
	private SeatLayoutType layoutType;

	/** Number of normal rows (rows split by the aisle). Named rowCount because ROWS is reserved in MySQL 8. */
	@NotNull(message = "Row count is mandatory")
	@Min(value = 1, message = "A layout needs at least 1 row")
	@Max(value = 20, message = "A layout can have at most 20 rows")
	private Integer rowCount;

	/** Optional full-width back row (no aisle), 0 if none. */
	@Min(value = 0, message = "Back row seats cannot be negative")
	@Max(value = 6, message = "Back row can have at most 6 seats")
	private Integer backRowSeats = 0;

	public SeatLayout(String name, SeatLayoutType layoutType, Integer rowCount, Integer backRowSeats) {
		this.name = name;
		this.layoutType = layoutType;
		this.rowCount = rowCount;
		this.backRowSeats = backRowSeats;
	}

	public int getTotalSeats() {
		int back = backRowSeats == null ? 0 : backRowSeats;
		return rowCount * layoutType.getSeatsPerRow() + back;
	}
}

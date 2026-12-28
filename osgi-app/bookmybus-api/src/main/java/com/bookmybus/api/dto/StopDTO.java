package com.bookmybus.api.dto;

import java.io.Serializable;

/** An intermediate stop to add to a route. A null stopOrder puts it at the end. */
public record StopDTO(String stopName, Integer stopOrder, Integer kmFromOrigin, Integer minutesFromOrigin)
		implements Serializable {
}

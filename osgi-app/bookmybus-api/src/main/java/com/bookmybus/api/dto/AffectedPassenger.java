package com.bookmybus.api.dto;

import java.io.Serializable;

/** A passenger booked on a trip (supplied by the booking module, Module 3). */
public record AffectedPassenger(Long userId, String fullName, String contact) implements Serializable {
}

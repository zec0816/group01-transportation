package com.masai.dto;

/** Module 2 - a passenger booked on a trip that was delayed or cancelled. */
public record AffectedPassenger(Integer userId, String name, String email, String contact, Integer reservationId) {
}

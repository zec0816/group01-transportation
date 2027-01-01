package com.masai.event;

/**
 * Module 3 -> Module 5 contract: publish this when a booking is confirmed and Module 5 puts a
 * BOOKING_CONFIRMED message in the passenger's notification centre.
 */
public record BookingConfirmedEvent(Integer userId, String message) {
}

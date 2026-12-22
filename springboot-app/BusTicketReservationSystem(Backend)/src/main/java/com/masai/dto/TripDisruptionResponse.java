package com.masai.dto;

import java.util.List;

import com.masai.model.Trip;

/** Module 2 - result of a delay/cancel: the updated trip and the passengers that were notified. */
public record TripDisruptionResponse(Trip trip, int passengersNotified, List<AffectedPassenger> passengers) {
}

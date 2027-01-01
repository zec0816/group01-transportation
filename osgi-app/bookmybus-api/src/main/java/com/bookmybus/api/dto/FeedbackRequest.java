package com.bookmybus.api.dto;

/** Module 5 - a review to save. Ratings run from 1 to 10; when editing, a null field keeps its old value. */
public record FeedbackRequest(Integer driverRating, Integer serviceRating, Integer overallRating, String comments) {
}

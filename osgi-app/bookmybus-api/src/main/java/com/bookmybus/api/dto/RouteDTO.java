package com.bookmybus.api.dto;

import java.io.Serializable;

/** Create a route (routeId null) or update one; null fields are left unchanged on update. */
public record RouteDTO(Long routeId, String routeFrom, String routeTo, Integer distanceKm, Integer durationMinutes)
		implements Serializable {
}

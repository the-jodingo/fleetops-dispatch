package com.devops.fleetops.model;

import java.math.BigDecimal;
import java.time.Instant;

public record DispatchOrder(
    String dispatchId,
    String vehicleId,
    String origin,
    String destination,
    BigDecimal distanceKm,
    BigDecimal estimatedHours,
    String slaTier,
    String status,
    Instant dispatchedAt
) {}

package com.devops.fleetops.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreateDispatchRequest(
    @NotBlank(message = "Vehicle ID is required")
    String vehicleId,

    @NotBlank(message = "Origin is required")
    String origin,

    @NotBlank(message = "Destination is required")
    String destination,

    @NotNull(message = "Distance (km) is required")
    @DecimalMin(value = "1.0", message = "Distance must be at least 1 km")
    BigDecimal distanceKm
) {}

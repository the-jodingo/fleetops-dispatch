package com.devops.fleetops.service;

import com.devops.fleetops.model.CreateDispatchRequest;
import com.devops.fleetops.model.DispatchOrder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DispatchService {

    private static final BigDecimal AVG_SPEED_KMH = new BigDecimal("72.0");
    private final Map<String, DispatchOrder> orders = new ConcurrentHashMap<>();

    public DispatchService() {
        createDispatch(new CreateDispatchRequest("TRK-401", "Tulsa, OK", "Dallas, TX", new BigDecimal("415")));
        createDispatch(new CreateDispatchRequest("TRK-812", "Kansas City, MO", "Denver, CO", new BigDecimal("970")));
    }

    public DispatchOrder createDispatch(CreateDispatchRequest request) {
        BigDecimal etaHours = request.distanceKm()
            .divide(AVG_SPEED_KMH, 1, RoundingMode.HALF_UP);

        String slaTier = etaHours.compareTo(new BigDecimal("8.0")) <= 0 ? "SAME_DAY" : "LONG_HAUL";
        String id = "DSP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        DispatchOrder order = new DispatchOrder(
            id,
            request.vehicleId().trim().toUpperCase(),
            request.origin().trim(),
            request.destination().trim(),
            request.distanceKm().setScale(1, RoundingMode.HALF_UP),
            etaHours,
            slaTier,
            "IN_TRANSIT",
            Instant.now()
        );
        orders.put(id, order);
        return order;
    }

    public List<DispatchOrder> listDispatches() {
        List<DispatchOrder> list = new ArrayList<>(orders.values());
        list.sort(Comparator.comparing(DispatchOrder::dispatchedAt).reversed());
        return list;
    }

    public Optional<DispatchOrder> markDelivered(String dispatchId) {
        DispatchOrder existing = orders.get(dispatchId);
        if (existing == null) {
            return Optional.empty();
        }
        DispatchOrder delivered = new DispatchOrder(
            existing.dispatchId(),
            existing.vehicleId(),
            existing.origin(),
            existing.destination(),
            existing.distanceKm(),
            existing.estimatedHours(),
            existing.slaTier(),
            "DELIVERED",
            existing.dispatchedAt()
        );
        orders.put(dispatchId, delivered);
        return Optional.of(delivered);
    }
}

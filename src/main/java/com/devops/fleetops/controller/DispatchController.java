package com.devops.fleetops.controller;

import com.devops.fleetops.model.CreateDispatchRequest;
import com.devops.fleetops.model.DispatchOrder;
import com.devops.fleetops.service.DispatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "service", "fleetops-dispatch",
            "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/dispatches")
    public List<DispatchOrder> listDispatches() {
        return dispatchService.listDispatches();
    }

    @PostMapping("/dispatches")
    public ResponseEntity<DispatchOrder> create(@Valid @RequestBody CreateDispatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dispatchService.createDispatch(request));
    }

    @PostMapping("/dispatches/{dispatchId}/deliver")
    public ResponseEntity<DispatchOrder> deliver(@PathVariable String dispatchId) {
        return dispatchService.markDelivered(dispatchId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(err -> err.getField() + ": " + err.getDefaultMessage())
            .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}

package org.stockmarket.stockapi.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.stockmarket.stockapi.dto.request.PriceAlertRequest;
import org.stockmarket.stockapi.dto.response.PriceAlertResponse;
import org.stockmarket.stockapi.security.UserPrincipal;
import org.stockmarket.stockapi.service.PriceAlertService;

import java.util.List;

/**
 * Price alert management endpoints, scoped to the authenticated user.
 * Alerts are stored in Redis; no Postgres table is required.
 */
@RestController
@RequestMapping("/api/v1/me/alerts")
@RequiredArgsConstructor
public class PriceAlertController {

    private final PriceAlertService priceAlertService;

    @GetMapping
    public ResponseEntity<List<PriceAlertResponse>> getAlerts(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(priceAlertService.getAlerts(principal.getId()));
    }

    @PostMapping
    public ResponseEntity<PriceAlertResponse> createAlert(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PriceAlertRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(priceAlertService.createAlert(principal.getId(), request));
    }

    @DeleteMapping("/{alertId}")
    public ResponseEntity<Void> deleteAlert(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String alertId
    ) {
        priceAlertService.deleteAlert(principal.getId(), alertId);
        return ResponseEntity.noContent().build();
    }
}

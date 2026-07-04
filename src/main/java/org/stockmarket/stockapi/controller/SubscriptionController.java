package org.stockmarket.stockapi.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.stockmarket.stockapi.dto.request.SubscribeStockRequest;
import org.stockmarket.stockapi.dto.response.SubscriptionResponse;
import org.stockmarket.stockapi.security.UserPrincipal;
import org.stockmarket.stockapi.service.SubscriptionService;

import java.util.List;

/**
 * Lets the authenticated user manage their own stock subscriptions.
 * Scoped entirely to the JWT principal — there's no {@code userId} path
 * variable, so there's nothing to spoof.
 */
@RestController
@RequestMapping("/api/v1/me/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    public ResponseEntity<List<SubscriptionResponse>> getSubscriptions(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(subscriptionService.getSubscriptions(principal.getId()));
    }

    @PostMapping
    public ResponseEntity<SubscriptionResponse> subscribe(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SubscribeStockRequest request
    ) {
        SubscriptionResponse response = subscriptionService.subscribe(principal.getId(), request.getSymbol());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{symbol}")
    public ResponseEntity<Void> unsubscribe(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String symbol
    ) {
        subscriptionService.unsubscribe(principal.getId(), symbol.toUpperCase());
        return ResponseEntity.noContent().build();
    }
}

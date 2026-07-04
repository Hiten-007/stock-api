package org.stockmarket.stockapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.stockmarket.stockapi.dto.response.StockFeedItemResponse;
import org.stockmarket.stockapi.security.UserPrincipal;
import org.stockmarket.stockapi.service.UserFeedService;

import java.util.List;

/**
 * Serves the authenticated user's personalised feed — latest prices for
 * subscribed symbols only.
 */
@RestController
@RequestMapping("/api/v1/me/feed")
@RequiredArgsConstructor
public class UserFeedController {

    private final UserFeedService userFeedService;

    @GetMapping
    public ResponseEntity<List<StockFeedItemResponse>> getFeed(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(userFeedService.getFeed(principal.getId()));
    }
}

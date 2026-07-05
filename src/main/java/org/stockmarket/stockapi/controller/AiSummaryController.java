package org.stockmarket.stockapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.stockmarket.stockapi.dto.response.AiSummaryResponse;
import org.stockmarket.stockapi.service.AiSummaryService;

/**
 * AI-powered market summary endpoint. Kept separate from
 * {@link StockController} so the two can evolve independently.
 */
@RestController
@RequestMapping("/api/v1/stocks")
@RequiredArgsConstructor
public class AiSummaryController {

    private final AiSummaryService aiSummaryService;

    @GetMapping("/{symbol}/summary")
    public ResponseEntity<AiSummaryResponse> getSummary(@PathVariable String symbol) {
        return ResponseEntity.ok(aiSummaryService.generateSummary(symbol.toUpperCase()));
    }
}

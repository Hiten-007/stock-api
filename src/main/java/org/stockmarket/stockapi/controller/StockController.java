package org.stockmarket.stockapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.stockmarket.stockapi.dto.response.CandleResponse;
import org.stockmarket.stockapi.dto.response.StockHistoryResponse;
import org.stockmarket.stockapi.dto.response.StockStatsResponse;
import org.stockmarket.stockapi.enums.CandleInterval;
import org.stockmarket.stockapi.exception.BadRequestException;
import org.stockmarket.stockapi.service.CandleService;
import org.stockmarket.stockapi.service.StockHistoryService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/stocks")
@RequiredArgsConstructor
public class StockController {

    private final StockHistoryService stockHistoryService;
    private final CandleService candleService;

    @GetMapping("/{symbol}/history")
    public ResponseEntity<Page<StockHistoryResponse>> getHistory(
            @PathVariable String symbol,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<StockHistoryResponse> response = stockHistoryService.getHistory(
                symbol.toUpperCase(), from, to, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{symbol}/stats")
    public ResponseEntity<StockStatsResponse> getStats(
            @PathVariable String symbol
    ) {
        StockStatsResponse response = stockHistoryService.getStats(symbol.toUpperCase());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{symbol}/candles")
    public ResponseEntity<List<CandleResponse>> getCandles(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "5m") String interval,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        CandleInterval candleInterval;
        try {
            candleInterval = CandleInterval.fromLabel(interval);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }

        LocalDateTime effectiveFrom = from != null ? from : LocalDateTime.now().minusDays(1);
        LocalDateTime effectiveTo   = to   != null ? to   : LocalDateTime.now();

        return ResponseEntity.ok(candleService.getCandles(symbol.toUpperCase(), candleInterval, effectiveFrom, effectiveTo));
    }
}


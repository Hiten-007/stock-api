package org.stockmarket.stockapi.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.stockmarket.stockapi.dto.response.StockHistoryResponse;
import org.stockmarket.stockapi.dto.response.StockStatsResponse;

import java.time.LocalDateTime;

public interface StockHistoryService {

    Page<StockHistoryResponse> getHistory(
            String symbol,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable
    );

    StockStatsResponse getStats(String symbol);
}

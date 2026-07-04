package org.stockmarket.stockapi.service;

import org.stockmarket.stockapi.dto.response.CandleResponse;
import org.stockmarket.stockapi.enums.CandleInterval;

import java.time.LocalDateTime;
import java.util.List;

public interface CandleService {

    List<CandleResponse> getCandles(
            String symbol,
            CandleInterval interval,
            LocalDateTime from,
            LocalDateTime to
    );
}

package org.stockmarket.stockapi.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.stockmarket.stockapi.config.StockMetadata;
import org.stockmarket.stockapi.dto.response.StockHistoryResponse;
import org.stockmarket.stockapi.dto.response.StockStatsResponse;
import org.stockmarket.stockapi.exception.ResourceNotFoundException;
import org.stockmarket.stockapi.repository.StockTickRepository;
import org.stockmarket.stockapi.service.StockHistoryService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockHistoryServiceImpl implements StockHistoryService {

    private static final LocalTime MARKET_OPEN_TIME = LocalTime.of(21, 30);

    private final StockTickRepository stockTickRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final StockMetadata stockMetadata;

    @Value("${stock.price.key-prefix}")
    private String keyPrefix;

    @Override
    public Page<StockHistoryResponse> getHistory(
            String symbol,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable
    ) {
        if (!stockMetadata.isSupported(symbol)) {
            throw new ResourceNotFoundException("Stock not found with symbol: " + symbol);
        }

        LocalDateTime effectiveFrom =
                from != null ? from : LocalDateTime.now().minusDays(1);

        LocalDateTime effectiveTo =
                to != null ? to : LocalDateTime.now();

        log.info(
                "Fetching history for symbol: '{}' | from: {} | to: {}",
                symbol,
                effectiveFrom,
                effectiveTo
        );

        return stockTickRepository
                .findAllBySymbolAndTickTimeBetweenOrderByTickTimeDesc(
                        symbol,
                        effectiveFrom,
                        effectiveTo,
                        pageable
                )
                .map(StockHistoryResponse::fromEntity);
    }

    @Override
    public StockStatsResponse getStats(String symbol) {

        if (!stockMetadata.isSupported(symbol)) {
            throw new ResourceNotFoundException("Stock not found with symbol: " + symbol);
        }

        LocalDateTime sessionStart = getCurrentMarketSessionStart();

        BigDecimal dayHigh = stockTickRepository
                .findDayHigh(symbol, sessionStart)
                .orElse(null);

        BigDecimal dayLow = stockTickRepository
                .findDayLow(symbol, sessionStart)
                .orElse(null);

        BigDecimal openPrice = stockTickRepository
                .findOpenPrice(symbol, sessionStart)
                .orElse(null);

        long tickCount = stockTickRepository
                .countBySymbolAndTickTimeAfter(symbol, sessionStart);

        BigDecimal currentPrice = getCurrentPriceFromRedis(symbol);

        BigDecimal change = null;
        BigDecimal changePercent = null;

        if (currentPrice != null
                && openPrice != null
                && openPrice.compareTo(BigDecimal.ZERO) != 0) {

            change = currentPrice
                    .subtract(openPrice)
                    .setScale(4, RoundingMode.HALF_UP);

            changePercent = change
                    .divide(openPrice, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        log.info(
                "Stats computed for symbol: '{}' | sessionStart: {} | high: {} | low: {} | open: {} | ticks: {}",
                symbol,
                sessionStart,
                dayHigh,
                dayLow,
                openPrice,
                tickCount
        );

        return StockStatsResponse.builder()
                .symbol(symbol)
                .companyName(stockMetadata.getCompanyName(symbol))
                .marketCap(stockMetadata.getMarketCap(symbol))
                .currentPrice(currentPrice)
                .openPrice(openPrice)
                .dayHigh(dayHigh)
                .dayLow(dayLow)
                .change(change)
                .changePercent(changePercent)
                .tickCount(tickCount)
                .build();
    }

    private LocalDateTime getCurrentMarketSessionStart() {

        LocalDateTime now = LocalDateTime.now();

        return now.toLocalTime().isBefore(MARKET_OPEN_TIME)
                ? now.minusDays(1)
                .toLocalDate()
                .atTime(MARKET_OPEN_TIME)
                : now.toLocalDate()
                .atTime(MARKET_OPEN_TIME);
    }

    private BigDecimal getCurrentPriceFromRedis(String symbol) {

        String rawValue = stringRedisTemplate
                .opsForValue()
                .get(keyPrefix + ":" + symbol);

        if (rawValue == null) {
            return null;
        }

        try {
            return new BigDecimal(rawValue);
        } catch (NumberFormatException e) {
            log.warn(
                    "Invalid price in Redis for symbol: '{}' | value: '{}'",
                    symbol,
                    rawValue
            );
            return null;
        }
    }
}
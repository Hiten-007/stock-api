package org.stockmarket.stockapi.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.stockmarket.stockapi.config.StockMetadata;
import org.stockmarket.stockapi.dto.response.CandleResponse;
import org.stockmarket.stockapi.entity.StockTick;
import org.stockmarket.stockapi.enums.CandleInterval;
import org.stockmarket.stockapi.exception.BadRequestException;
import org.stockmarket.stockapi.exception.ResourceNotFoundException;
import org.stockmarket.stockapi.repository.StockTickRepository;
import org.stockmarket.stockapi.service.CandleService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandleServiceImpl implements CandleService {

    private final StockTickRepository stockTickRepository;
    private final StockMetadata stockMetadata;

    private static final int MAX_TICKS = 10_000;

    @Override
    public List<CandleResponse> getCandles(
            String symbol,
            CandleInterval interval,
            LocalDateTime from,
            LocalDateTime to
    ) {
        if (!stockMetadata.isSupported(symbol)) {
            throw new ResourceNotFoundException("Stock not found with symbol: " + symbol);
        }

        if (from.isAfter(to)) {
            throw new BadRequestException("'from' must be before 'to'");
        }

        // fetching ticks from PG (oldest to newest)
        List<StockTick> ticks = stockTickRepository
                .findAllBySymbolAndTickTimeBetweenOrderByTickTimeDesc(
                        symbol,
                        from,
                        to,
                        PageRequest.of(0, MAX_TICKS, Sort.by("tickTime").ascending())
                )
                .getContent();

        if (ticks.isEmpty()) {
            log.info("No ticks found for symbol: '{}' between {} and {}", symbol, from, to);
            return List.of();
        }

        log.info("Building {} candles for symbol: '{}' | ticks: {} | from: {} | to: {}",
                interval.getLabel(), symbol, ticks.size(), from, to);

        return buildCandles(ticks, interval);
    }

    private List<CandleResponse> buildCandles(List<StockTick> ticks, CandleInterval interval) {
        Map<LocalDateTime, List<StockTick>> buckets = new LinkedHashMap<>();

        for (StockTick tick : ticks) {
            LocalDateTime bucketStart = truncateToBucket(tick.getTickTime(), interval);
            buckets.computeIfAbsent(bucketStart, k -> new ArrayList<>()).add(tick);
        }

        List<CandleResponse> candles = new ArrayList<>(buckets.size());

        for (Map.Entry<LocalDateTime, List<StockTick>> entry : buckets.entrySet()) {
            LocalDateTime bucketStart = entry.getKey();
            List<StockTick> bucketTicks = entry.getValue();

            bucketTicks.sort(Comparator.comparing(StockTick::getTickTime));

            BigDecimal open   = bucketTicks.get(0).getPrice();
            BigDecimal close  = bucketTicks.get(bucketTicks.size() - 1).getPrice();
            BigDecimal high   = bucketTicks.stream()
                    .map(StockTick::getPrice)
                    .max(BigDecimal::compareTo)
                    .orElse(open);
            BigDecimal low    = bucketTicks.stream()
                    .map(StockTick::getPrice)
                    .min(BigDecimal::compareTo)
                    .orElse(open);
            BigDecimal volume = bucketTicks.stream()
                    .map(t -> t.getVolume() != null ? t.getVolume() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            candles.add(CandleResponse.builder()
                    .timestamp(bucketStart)
                    .open(open)
                    .high(high)
                    .low(low)
                    .close(close)
                    .volume(volume)
                    .build());
        }

        return candles;
    }

    private LocalDateTime truncateToBucket(LocalDateTime time, CandleInterval interval) {
        if (interval == CandleInterval.ONE_DAY) {
            return time.truncatedTo(ChronoUnit.DAYS);
        }

        long totalMinutes = time.getHour() * 60L + time.getMinute();
        long bucketMinutes = (totalMinutes / interval.getMinutes()) * interval.getMinutes();

        return time.truncatedTo(ChronoUnit.DAYS)
                .plusMinutes(bucketMinutes);
    }
}

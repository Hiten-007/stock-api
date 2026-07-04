package org.stockmarket.stockapi.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.stockmarket.stockapi.config.StockMetadata;
import org.stockmarket.stockapi.dto.response.StockFeedItemResponse;
import org.stockmarket.stockapi.entity.StockTick;
import org.stockmarket.stockapi.repository.StockTickRepository;
import org.stockmarket.stockapi.repository.UserSubscriptionRepository;
import org.stockmarket.stockapi.service.UserFeedService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Builds the personalised landing page feed from the user's subscribed stocks.
 *
 * <p>Current price/volume come from Redis (written by the price-consumer);
 * if Redis has no cached value yet, falls back to the most recent Postgres
 * tick. % change is computed against this market session's open price, the
 * same convention used by {@link StockHistoryServiceImpl#getStats}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserFeedServiceImpl implements UserFeedService {

    private static final LocalTime MARKET_OPEN_TIME = LocalTime.of(21, 30);

    private final UserSubscriptionRepository subscriptionRepository;
    private final StockTickRepository stockTickRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final StockMetadata stockMetadata;

    @Value("${stock.price.key-prefix}")
    private String keyPrefix;

    @Override
    public List<StockFeedItemResponse> getFeed(Long userId) {
        List<String> symbols = subscriptionRepository.findByIdUserId(userId).stream()
                .map(sub -> sub.getId().getSymbol())
                .toList();

        LocalDateTime sessionStart = getCurrentMarketSessionStart();

        List<StockFeedItemResponse> feed = symbols.stream()
                .map(symbol -> buildFeedItem(symbol, sessionStart))
                .filter(item -> item.getPrice() != null)
                .toList();

        log.debug("Returning feed with {} items for userId={}", feed.size(), userId);
        return feed;
    }

    private StockFeedItemResponse buildFeedItem(String symbol, LocalDateTime sessionStart) {
        Optional<StockTick> latestTick = stockTickRepository.findTopBySymbolOrderByTickTimeDesc(symbol);

        BigDecimal currentPrice = getCurrentPriceFromRedis(symbol)
                .or(() -> latestTick.map(StockTick::getPrice))
                .orElse(null);

        if (currentPrice == null) {
            return StockFeedItemResponse.builder().symbol(symbol).build();
        }

        BigDecimal volume = latestTick.map(StockTick::getVolume).orElse(null);
        LocalDateTime timestamp = latestTick.map(StockTick::getTickTime).orElse(null);

        BigDecimal openPrice = stockTickRepository
                .findOpenPrice(symbol, sessionStart)
                .orElse(currentPrice);

        return StockFeedItemResponse.builder()
                .symbol(symbol)
                .companyName(stockMetadata.getCompanyName(symbol))
                .price(currentPrice)
                .volume(volume)
                .changePercent(computePercentChange(currentPrice, openPrice))
                .timestamp(timestamp)
                .build();
    }

    private BigDecimal computePercentChange(BigDecimal current, BigDecimal open) {
        if (open == null || open.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return current.subtract(open)
                .divide(open, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Optional<BigDecimal> getCurrentPriceFromRedis(String symbol) {
        String rawValue = stringRedisTemplate.opsForValue().get(keyPrefix + ":" + symbol);

        if (rawValue == null) {
            return Optional.empty();
        }

        try {
            return Optional.of(new BigDecimal(rawValue));
        } catch (NumberFormatException e) {
            log.warn("Invalid price in Redis for symbol: '{}' | value: '{}'", symbol, rawValue);
            return Optional.empty();
        }
    }

    private LocalDateTime getCurrentMarketSessionStart() {
        LocalDateTime now = LocalDateTime.now();

        return now.toLocalTime().isBefore(MARKET_OPEN_TIME)
                ? now.minusDays(1).toLocalDate().atTime(MARKET_OPEN_TIME)
                : now.toLocalDate().atTime(MARKET_OPEN_TIME);
    }
}

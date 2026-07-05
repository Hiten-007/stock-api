package org.stockmarket.stockapi.service.impl;

import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.stockmarket.stockapi.dto.request.PriceAlertRequest;
import org.stockmarket.stockapi.dto.response.PriceAlertResponse;
import org.stockmarket.stockapi.exception.BadRequestException;
import org.stockmarket.stockapi.exception.ResourceNotFoundException;
import org.stockmarket.stockapi.service.PriceAlertService;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Price alert service — stores alerts as a JSON map in Redis.
 *
 * <p>Redis structure: HASH  key="price_alerts:{userId}"
 *                          field=alertId  value=JSON(PriceAlertResponse)
 *
 * <p>No Postgres table is created; the existing DB schema is preserved.
 * {@link org.stockmarket.stockapi.scheduler.AlertCheckScheduler} reads and
 * clears entries from the same hash once an alert fires.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PriceAlertServiceImpl implements PriceAlertService {

    private static final String KEY_PREFIX = "price_alerts:";
    private static final Map<String, String> STOCK_NAMES = Map.of(
            "AAPL",  "Apple Inc.",
            "MSFT",  "Microsoft Corporation",
            "TSLA",  "Tesla Inc.",
            "GOOGL", "Alphabet Inc.",
            "AMZN",  "Amazon.com Inc."
    );

    private final RedisTemplate<String, Object> redisTemplate;
    private final JsonMapper jsonMapper;

    @Override
    public List<PriceAlertResponse> getAlerts(Long userId) {
        return fetchAlerts(userId);
    }

    @Override
    public PriceAlertResponse createAlert(Long userId, PriceAlertRequest request) {
        List<PriceAlertResponse> existing = fetchAlerts(userId);
        String sym = request.getSymbol();

        // Prevent duplicate alert for same symbol+direction+threshold
        boolean duplicate = existing.stream().anyMatch(a ->
                a.getSymbol().equals(sym) && a.getDirection() == request.getDirection()
                        && a.getThreshold().compareTo(request.getThreshold()) == 0);
        if (duplicate) {
            throw new BadRequestException("An identical alert for " + sym + " already exists");
        }

        PriceAlertResponse alert = PriceAlertResponse.builder()
                .alertId(UUID.randomUUID().toString())
                .symbol(sym)
                .symbolName(STOCK_NAMES.getOrDefault(sym, sym))
                .threshold(request.getThreshold())
                .direction(request.getDirection())
                .createdAt(LocalDateTime.now())
                .build();

        String key = KEY_PREFIX + userId;
        redisTemplate.opsForHash().put(key, alert.getAlertId(), alert);
        log.info("Alert created for userId={} symbol={} dir={} threshold={}",
                userId, sym, alert.getDirection(), alert.getThreshold());

        return alert;
    }

    @Override
    public void deleteAlert(Long userId, String alertId) {
        String key = KEY_PREFIX + userId;
        Boolean existed = redisTemplate.opsForHash().hasKey(key, alertId);
        if (!Boolean.TRUE.equals(existed)) {
            throw new ResourceNotFoundException("Alert not found: " + alertId);
        }

        redisTemplate.opsForHash().delete(key, alertId);
        log.info("Alert {} deleted for userId={}", alertId, userId);
    }

    // ── Private helpers ───────────────────────────────────────────────

    private List<PriceAlertResponse> fetchAlerts(Long userId) {
        String key = KEY_PREFIX + userId;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        if (entries == null || entries.isEmpty()) return Collections.emptyList();

        return entries.values().stream()
                .map(raw -> jsonMapper.convertValue(raw, PriceAlertResponse.class))
                .sorted(Comparator.comparing(PriceAlertResponse::getCreatedAt).reversed())
                .toList();
    }
}

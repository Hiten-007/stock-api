package org.stockmarket.stockapi.scheduler;

// Jackson 3 namespace migration
import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.stockmarket.stockapi.config.StockMetadata;
import org.stockmarket.stockapi.dto.response.PriceAlertResponse;
import org.stockmarket.stockapi.entity.User;
import org.stockmarket.stockapi.enums.AlertDirection;
import org.stockmarket.stockapi.repository.UserRepository;
import org.stockmarket.stockapi.service.EmailService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class AlertCheckScheduler {

    private static final String ALERTS_KEY_PREFIX = "price_alerts:";
    private static final String FIRED_KEY_PREFIX  = "price_alert_fired:";
    private static final long FIRED_TTL_DAYS = 30;
    private static final int SCAN_COUNT = 100;

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate           stringRedisTemplate;
    private final JsonMapper                    jsonMapper; // Migrated to Jackson 3 JsonMapper
    private final UserRepository                userRepository;
    private final StockMetadata                 stockMetadata;
    private final EmailService                  emailService;

    @Value("${stock.price.key-prefix}")
    private String priceKeyPrefix;

    @Scheduled(initialDelayString = "${app.alerts.initial-delay-ms:10000}",
            fixedDelayString   = "${app.alerts.check-interval-ms:60000}")
    public void checkAlerts() {
        log.debug("[ALERT-SCHEDULER] Starting alert check tick");

        List<String> alertKeys = scanAlertKeys();
        if (alertKeys.isEmpty()) {
            log.debug("[ALERT-SCHEDULER] No alert keys found — nothing to check");
            return;
        }

        Map<String, BigDecimal> livePrices = snapshotLivePrices();
        if (livePrices.isEmpty()) {
            log.warn("[ALERT-SCHEDULER] No live prices available — skipping check");
            return;
        }

        for (String alertKey : alertKeys) {
            Long userId = parseUserId(alertKey);
            if (userId == null) continue;

            Map<Object, Object> rawEntries = redisTemplate.opsForHash().entries(alertKey);
            if (rawEntries == null || rawEntries.isEmpty()) continue;

            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                log.warn("[ALERT-SCHEDULER] userId={} not found in DB — skipping", userId);
                continue;
            }

            for (Map.Entry<Object, Object> entry : rawEntries.entrySet()) {
                String alertId = String.valueOf(entry.getKey());
                PriceAlertResponse alert = parseAlert(entry.getValue());
                if (alert == null) continue;

                BigDecimal livePrice = livePrices.get(alert.getSymbol());
                if (livePrice == null) {
                    log.debug("[ALERT-SCHEDULER] No live price for symbol={}", alert.getSymbol());
                    continue;
                }

                if (isTriggered(alert, livePrice)) {
                    handleTriggeredAlert(alertKey, alertId, user, alert, livePrice);
                }
            }
        }

        log.debug("[ALERT-SCHEDULER] Alert check tick complete");
    }

    private boolean isTriggered(PriceAlertResponse alert, BigDecimal livePrice) {
        int cmp = livePrice.compareTo(alert.getThreshold());
        return alert.getDirection() == AlertDirection.ABOVE ? cmp >= 0 : cmp <= 0;
    }

    private void handleTriggeredAlert(String alertKey, String alertId,
                                      User user, PriceAlertResponse alert,
                                      BigDecimal livePrice) {

        String firedKey = FIRED_KEY_PREFIX + alertId;

        Boolean isFirstFire = redisTemplate.opsForValue()
                .setIfAbsent(firedKey, "1", FIRED_TTL_DAYS, TimeUnit.DAYS);

        if (!Boolean.TRUE.equals(isFirstFire)) {
            log.debug("[ALERT-SCHEDULER] Alert {} already fired — skipping", alertId);
            return;
        }

        log.info("[ALERT-SCHEDULER] Trigger! userId={} symbol={} dir={} threshold={} livePrice={}",
                user.getId(), alert.getSymbol(), alert.getDirection(),
                alert.getThreshold(), livePrice);

        alert.setTriggeredAt(LocalDateTime.now());

        emailService.sendPriceAlertEmail(user, alert, livePrice);

        redisTemplate.opsForHash().delete(alertKey, alertId);
    }

    private List<String> scanAlertKeys() {
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions()
                .match(ALERTS_KEY_PREFIX + "*")
                .count(SCAN_COUNT)
                .build();

        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            cursor.forEachRemaining(keys::add);
        } catch (Exception e) {
            log.error("[ALERT-SCHEDULER] Error scanning alert keys", e);
        }
        return keys;
    }

    private Map<String, BigDecimal> snapshotLivePrices() {
        Map<String, BigDecimal> livePrices = new LinkedHashMap<>();
        // Implementation logic for fetching prices based on stockMetadata and priceKeyPrefix...
        return livePrices;
    }

    private Long parseUserId(String alertKey) {
        try {
            return Long.parseLong(alertKey.replace(ALERTS_KEY_PREFIX, ""));
        } catch (NumberFormatException e) {
            log.error("[ALERT-SCHEDULER] Failed to parse user ID from key: {}", alertKey);
            return null;
        }
    }

    private PriceAlertResponse parseAlert(Object rawValue) {
        if (rawValue instanceof PriceAlertResponse) {
            return (PriceAlertResponse) rawValue;
        }
        try {
            // Polymorphic fallback when generic jackson returns mapped values
            return jsonMapper.convertValue(rawValue, PriceAlertResponse.class);
        } catch (Exception e) {
            log.error("[ALERT-SCHEDULER] Error parsing alert object", e);
            return null;
        }
    }
}

package org.stockmarket.stockapi.service;

import org.stockmarket.stockapi.dto.response.PriceAlertResponse;
import org.stockmarket.stockapi.entity.User;

import java.math.BigDecimal;

/**
 * Async email dispatch service.
 *
 * <p>All methods are fire-and-forget — they are annotated {@code @Async}
 * in the implementation and return void so callers are never blocked.
 */
public interface EmailService {

    /**
     * Sends a price-alert notification email to the user who owns the alert.
     *
     * @param user          the alert owner (must have a valid email address)
     * @param alert         the alert that was triggered
     * @param currentPrice  the live price that caused the trigger
     */
    void sendPriceAlertEmail(User user, PriceAlertResponse alert, BigDecimal currentPrice);
}

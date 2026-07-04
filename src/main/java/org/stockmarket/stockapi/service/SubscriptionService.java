package org.stockmarket.stockapi.service;

import org.stockmarket.stockapi.dto.response.SubscriptionResponse;

import java.util.List;

/**
 * Manages a user's subscriptions to stock symbols.
 */
public interface SubscriptionService {

    /**
     * Lists all symbols the given user is subscribed to.
     */
    List<SubscriptionResponse> getSubscriptions(Long userId);

    /**
     * Subscribes the user to a symbol.
     *
     * @throws org.stockmarket.stockapi.exception.ResourceNotFoundException if the symbol isn't supported
     * @throws org.stockmarket.stockapi.exception.BadRequestException       if already subscribed
     */
    SubscriptionResponse subscribe(Long userId, String symbol);

    /**
     * Unsubscribes the user from a symbol.
     *
     * @throws org.stockmarket.stockapi.exception.ResourceNotFoundException if no such subscription exists
     */
    void unsubscribe(Long userId, String symbol);
}

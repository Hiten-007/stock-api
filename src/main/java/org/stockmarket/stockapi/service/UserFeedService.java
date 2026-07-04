package org.stockmarket.stockapi.service;

import org.stockmarket.stockapi.dto.response.StockFeedItemResponse;

import java.util.List;

/**
 * Builds the personalised landing-page feed for the authenticated user.
 */
public interface UserFeedService {

    /**
     * Returns latest prices ONLY for the symbols the user has subscribed to.
     * Reads the subscription list from PostgreSQL, then resolves current
     * price/volume from Redis (falling back to the latest tick in Postgres).
     *
     * @param userId the authenticated user's ID
     */
    List<StockFeedItemResponse> getFeed(Long userId);
}

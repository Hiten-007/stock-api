package org.stockmarket.stockapi.service;

import org.stockmarket.stockapi.dto.request.PriceAlertRequest;
import org.stockmarket.stockapi.dto.response.PriceAlertResponse;

import java.util.List;

/**
 * Price alert CRUD service — alerts are stored in Redis, not Postgres.
 */
public interface PriceAlertService {

    List<PriceAlertResponse> getAlerts(Long userId);

    /**
     * @throws org.stockmarket.stockapi.exception.BadRequestException if an identical alert already exists
     */
    PriceAlertResponse createAlert(Long userId, PriceAlertRequest request);

    /**
     * @throws org.stockmarket.stockapi.exception.ResourceNotFoundException if no such alert exists
     */
    void deleteAlert(Long userId, String alertId);
}

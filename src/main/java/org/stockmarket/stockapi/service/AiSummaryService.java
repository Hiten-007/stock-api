package org.stockmarket.stockapi.service;

import org.stockmarket.stockapi.dto.response.AiSummaryResponse;

/**
 * AI-powered stock summary service — backed by Google Gemini.
 */
public interface AiSummaryService {

    /**
     * Generates a brief market summary for a stock symbol using recent Postgres history
     * and live Redis price as context for the Gemini model.
     */
    AiSummaryResponse generateSummary(String symbol);
}

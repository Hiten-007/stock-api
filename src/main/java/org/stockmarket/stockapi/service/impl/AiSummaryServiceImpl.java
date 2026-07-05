package org.stockmarket.stockapi.service.impl;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.stockmarket.stockapi.dto.response.AiSummaryResponse;
import org.stockmarket.stockapi.dto.response.StockStatsResponse;
import org.stockmarket.stockapi.entity.StockTick;
import org.stockmarket.stockapi.exception.ResourceNotFoundException;
import org.stockmarket.stockapi.repository.StockTickRepository;
import org.stockmarket.stockapi.service.AiSummaryService;
import org.stockmarket.stockapi.service.StockHistoryService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates AI market summaries using Google Gemini.
 *
 * <p>Context sent to Gemini:
 * <ul>
 *   <li>Company name and symbol</li>
 *   <li>Current price, day % change, high, low, open ({@link StockHistoryService#getStats})</li>
 *   <li>Last 30 ticks of price history (from Postgres)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiSummaryServiceImpl implements AiSummaryService {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.model:gemini-1.5-flash}")
    private String geminiModel;

    @Qualifier("geminiRestClient")
    private final RestClient geminiRestClient;

    private final StockHistoryService stockHistoryService;
    private final StockTickRepository stockTickRepository;
    private final JsonMapper jsonMapper;

    @Override
    public AiSummaryResponse generateSummary(String symbol) {
        String sym = symbol.toUpperCase();

        // Current price/stats snapshot for context
        StockStatsResponse stats = stockHistoryService.getStats(sym);

        // Last 30 ticks (newest first from the query), displayed oldest → newest
        List<StockTick> recentDesc = stockTickRepository.findTop30BySymbolOrderByTickTimeDesc(sym);
        if (recentDesc.isEmpty()) {
            throw new ResourceNotFoundException("No price data available for " + sym);
        }

        List<StockTick> sample = recentDesc.reversed();

        String priceTable = sample.stream()
                .map(t -> String.format("  %s → $%s (vol: %s)",
                        t.getTickTime().format(TS_FMT),
                        t.getPrice(),
                        t.getVolume() != null ? t.getVolume().toPlainString() : "N/A"))
                .collect(Collectors.joining("\n"));

        String prompt = buildPrompt(stats, priceTable, sample.size());
        String summary = callGemini(prompt, sym);

        return AiSummaryResponse.builder()
                .symbol(sym)
                .name(stats.getCompanyName())
                .summary(summary)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    // ── Private helpers ────────────────────────────────────────────────

    private String buildPrompt(StockStatsResponse stats, String priceTable, int sampleSize) {
        return String.format("""
                You are a professional financial market analyst. Analyze the following data \
                for %s (%s) and write a concise 6-7 sentence market summary. \
                Focus on price trend, momentum, and one actionable insight. \
                Do not include disclaimers or headers.

                === Market Snapshot ===
                Current Price : $%s
                Day Change    : %s%%
                Day High      : $%s
                Day Low       : $%s
                Open          : $%s
                Market Cap    : $%,.0f

                === Recent Price Ticks (last %d) ===
                %s
                """,
                stats.getCompanyName(), stats.getSymbol(),
                stats.getCurrentPrice(),
                stats.getChangePercent(),
                stats.getDayHigh(),
                stats.getDayLow(),
                stats.getOpenPrice(),
                stats.getMarketCap() != null ? stats.getMarketCap().doubleValue() : 0.0,
                sampleSize,
                priceTable
        );
    }

    private String callGemini(String prompt, String symbol) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            log.warn("Gemini API key not configured — returning placeholder summary");
            return "AI summary is not available because the Gemini API key has not been configured. "
                    + "Set GEMINI_API_KEY in your environment to enable this feature.";
        }

        try {
            String endpoint = "/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey;

            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", prompt)))
                    ),
                    "generationConfig", Map.of(
                            "maxOutputTokens", 300,
                            "temperature", 0.4
                    )
            );

            String responseJson = geminiRestClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            JsonNode root = jsonMapper.readTree(responseJson);
            String text = root
                    .path("candidates").get(0)
                    .path("content")
                    .path("parts").get(0)
                    .path("text").asText();

            log.info("Gemini summary generated for {}", symbol);
            return text.trim();

        } catch (Exception e) {
            log.error("Gemini API call failed for {}: {}", symbol, e.getMessage(), e);
            return "Unable to generate AI summary at this time. Please try again later.";
        }
    }
}

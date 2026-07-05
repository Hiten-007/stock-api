package org.stockmarket.stockapi.dto.response;

import lombok.*;

import java.time.LocalDateTime;

/**
 * AI-generated market summary for a stock symbol, via Gemini.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSummaryResponse {

    private String symbol;
    private String name;
    private String summary;
    private LocalDateTime generatedAt;
}

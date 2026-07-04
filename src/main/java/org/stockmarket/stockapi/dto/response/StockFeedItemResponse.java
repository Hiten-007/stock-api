package org.stockmarket.stockapi.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A single card in the personalised, subscription-based landing feed.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockFeedItemResponse {

    private String symbol;
    private String companyName;
    private BigDecimal price;
    private BigDecimal volume;
    private BigDecimal changePercent;
    private LocalDateTime timestamp;
}

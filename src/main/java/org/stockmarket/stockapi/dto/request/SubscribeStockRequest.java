package org.stockmarket.stockapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Request body for subscribing to a stock symbol.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscribeStockRequest {

    @NotBlank(message = "Symbol is required")
    @Size(max = 10, message = "Symbol must be 10 characters or fewer")
    @Pattern(
            regexp = "^(AAPL|MSFT|TSLA|GOOGL|AMZN)$",
            message = "Symbol must be one of: AAPL, MSFT, TSLA, GOOGL, AMZN"
    )
    private String symbol;

    /** Normalizes symbol to uppercase before the controller processes it. */
    public String getSymbol() {
        return symbol != null ? symbol.toUpperCase() : null;
    }
}

package org.stockmarket.stockapi.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import org.stockmarket.stockapi.enums.AlertDirection;

import java.math.BigDecimal;

/**
 * Request body for creating a price alert.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceAlertRequest {

    @NotBlank(message = "Symbol is required")
    @Pattern(regexp = "^(AAPL|MSFT|TSLA|GOOGL|AMZN)$", message = "Symbol must be one of: AAPL, MSFT, TSLA, GOOGL, AMZN")
    private String symbol;

    @NotNull(message = "Threshold price is required")
    @DecimalMin(value = "0.0001", message = "Threshold must be greater than zero")
    private BigDecimal threshold;

    @NotNull(message = "Direction is required (ABOVE or BELOW)")
    private AlertDirection direction;

    public String getSymbol() {
        return symbol != null ? symbol.toUpperCase() : null;
    }
}

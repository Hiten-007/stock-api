package org.stockmarket.stockapi.dto.response;

import lombok.*;
import org.stockmarket.stockapi.enums.AlertDirection;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a stored price alert for a user.
 *
 * <p>{@code triggeredAt} is {@code null} while the alert is active and is set
 * to the instant the scheduler fires the email. Clients can use this field to
 * distinguish a pending alert from one that has already been dispatched.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceAlertResponse {

    private String alertId;
    private String symbol;
    private String symbolName;
    private BigDecimal threshold;
    private AlertDirection direction;
    private LocalDateTime createdAt;

    /**
     * Set by the scheduler the moment this alert is triggered.
     * {@code null} for alerts that have not yet fired.
     */
    private LocalDateTime triggeredAt;
}

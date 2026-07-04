package org.stockmarket.stockapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

/**
 * Composite primary key for UserSubscription: (user_id, symbol).
 */
@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class UserSubscriptionId implements Serializable {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "symbol", length = 10)
    private String symbol;
}

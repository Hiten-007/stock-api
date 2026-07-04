package org.stockmarket.stockapi.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.stockmarket.stockapi.entity.UserSubscription;

import java.time.LocalDateTime;

/**
 * View of a single stock subscription belonging to a user.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionResponse {

    private String symbol;
    private String companyName;
    private LocalDateTime subscribedAt;

    public static SubscriptionResponse from(UserSubscription subscription, String companyName) {
        return SubscriptionResponse.builder()
                .symbol(subscription.getId().getSymbol())
                .companyName(companyName)
                .subscribedAt(subscription.getSubscribedAt())
                .build();
    }
}

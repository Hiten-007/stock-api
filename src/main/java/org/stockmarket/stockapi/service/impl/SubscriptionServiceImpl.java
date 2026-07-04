package org.stockmarket.stockapi.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.stockmarket.stockapi.config.StockMetadata;
import org.stockmarket.stockapi.dto.response.SubscriptionResponse;
import org.stockmarket.stockapi.entity.User;
import org.stockmarket.stockapi.entity.UserSubscription;
import org.stockmarket.stockapi.entity.UserSubscriptionId;
import org.stockmarket.stockapi.exception.BadRequestException;
import org.stockmarket.stockapi.exception.ResourceNotFoundException;
import org.stockmarket.stockapi.repository.UserRepository;
import org.stockmarket.stockapi.repository.UserSubscriptionRepository;
import org.stockmarket.stockapi.service.SubscriptionService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SubscriptionServiceImpl implements SubscriptionService {

    private final UserSubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final StockMetadata stockMetadata;

    @Override
    public List<SubscriptionResponse> getSubscriptions(Long userId) {
        return subscriptionRepository.findByIdUserId(userId).stream()
                .map(sub -> SubscriptionResponse.from(sub, stockMetadata.getCompanyName(sub.getId().getSymbol())))
                .toList();
    }

    @Override
    @Transactional
    public SubscriptionResponse subscribe(Long userId, String symbol) {
        if (!stockMetadata.isSupported(symbol)) {
            throw new ResourceNotFoundException("Stock not found with symbol: " + symbol);
        }

        if (subscriptionRepository.existsByIdUserIdAndIdSymbol(userId, symbol)) {
            throw new BadRequestException("Already subscribed to " + symbol);
        }

        // Reference proxy — avoids an extra SELECT since we only need the FK.
        User userRef = userRepository.getReferenceById(userId);

        UserSubscription subscription = UserSubscription.builder()
                .id(UserSubscriptionId.builder().userId(userId).symbol(symbol).build())
                .user(userRef)
                .build();

        UserSubscription saved = subscriptionRepository.save(subscription);
        log.info("userId={} subscribed to {}", userId, symbol);

        return SubscriptionResponse.from(saved, stockMetadata.getCompanyName(symbol));
    }

    @Override
    @Transactional
    public void unsubscribe(Long userId, String symbol) {
        if (!subscriptionRepository.existsByIdUserIdAndIdSymbol(userId, symbol)) {
            throw new ResourceNotFoundException("Subscription not found for symbol: " + symbol);
        }

        subscriptionRepository.deleteByUserIdAndSymbol(userId, symbol);
        log.info("userId={} unsubscribed from {}", userId, symbol);
    }
}

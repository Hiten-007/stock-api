package org.stockmarket.stockapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.stockmarket.stockapi.entity.UserSubscription;
import org.stockmarket.stockapi.entity.UserSubscriptionId;

import java.util.List;

/**
 * Repository for UserSubscription operations.
 */
public interface UserSubscriptionRepository extends JpaRepository<UserSubscription, UserSubscriptionId> {

    List<UserSubscription> findByIdUserId(Long userId);

    boolean existsByIdUserIdAndIdSymbol(Long userId, String symbol);

    @Modifying
    @Query("DELETE FROM UserSubscription us WHERE us.id.userId = :userId AND us.id.symbol = :symbol")
    void deleteByUserIdAndSymbol(@Param("userId") Long userId, @Param("symbol") String symbol);
}

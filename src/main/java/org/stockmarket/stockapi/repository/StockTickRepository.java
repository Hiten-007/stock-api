package org.stockmarket.stockapi.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.stockmarket.stockapi.entity.StockTick;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockTickRepository extends JpaRepository<StockTick, Long> {

    // paginated ticks for a symbol within an optional time range
    Page<StockTick> findAllBySymbolAndTickTimeBetweenOrderByTickTimeDesc(
            String symbol,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable
    );

    // highest price for a symbol today
    @Query("SELECT MAX(s.price) FROM StockTick s WHERE s.symbol = :symbol AND s.tickTime >= :from")
    Optional<BigDecimal> findDayHigh(@Param("symbol") String symbol, @Param("from") LocalDateTime from);

    // lowest price for a symbol today
    @Query("SELECT MIN(s.price) FROM StockTick s WHERE s.symbol = :symbol AND s.tickTime >= :from")
    Optional<BigDecimal> findDayLow(@Param("symbol") String symbol, @Param("from") LocalDateTime from);

    // opening price (first tick of the day)
    @Query("SELECT s.price FROM StockTick s WHERE s.symbol = :symbol AND s.tickTime >= :from ORDER BY s.tickTime ASC LIMIT 1")
    Optional<BigDecimal> findOpenPrice(@Param("symbol") String symbol, @Param("from") LocalDateTime from);

    // total tick count for a symbol today
    long countBySymbolAndTickTimeAfter(String symbol, LocalDateTime from);

    // most recent tick for a symbol, used as a fallback when Redis has no cached price
    Optional<StockTick> findTopBySymbolOrderByTickTimeDesc(String symbol);

    // last 30 ticks for a symbol (newest first), used to give the AI summary recent context
    List<StockTick> findTop30BySymbolOrderByTickTimeDesc(String symbol);
}
package org.stockmarket.stockapi.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.stockmarket.stockapi.entity.StockTick;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockHistoryResponse {

    private Long id;
    private String symbol;
    private BigDecimal price;
    private BigDecimal volume;
    private LocalDateTime tickTime;

    public static StockHistoryResponse fromEntity(StockTick tick) {
        return StockHistoryResponse.builder()
                .id(tick.getId())
                .symbol(tick.getSymbol())
                .price(tick.getPrice())
                .volume(tick.getVolume())
                .tickTime(tick.getTickTime())
                .build();
    }
}


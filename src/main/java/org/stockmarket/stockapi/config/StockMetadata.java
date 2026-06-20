package org.stockmarket.stockapi.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class StockMetadata {

    private static final Map<String, String> COMPANY_NAMES = Map.of(
            "AAPL", "Apple Inc.",
            "AMZN", "Amazon.com Inc.",
            "MSFT", "Microsoft Corporation",
            "GOOGL", "Alphabet Inc.",
            "TSLA", "Tesla Inc."
    );

    private static final Map<String, BigDecimal> MARKET_CAPS = Map.of(
            "AAPL", new BigDecimal("4380000000000"),
            "AMZN", new BigDecimal("2630000000000"),
            "MSFT", new BigDecimal("2820000000000"),
            "GOOGL", new BigDecimal("4470000000000"),
            "TSLA", new BigDecimal("1250000000000")
    );

    public Map<String, String> getAll() {
        return COMPANY_NAMES;
    }

    public String getCompanyName(String symbol) {
        return COMPANY_NAMES.getOrDefault(symbol.toUpperCase(), symbol);
    }

    public boolean isSupported(String symbol) {
        return COMPANY_NAMES.containsKey(symbol.toUpperCase());
    }

    public BigDecimal getMarketCap(String symbol) {
        return MARKET_CAPS.getOrDefault(symbol.toUpperCase(), BigDecimal.ZERO);
    }
}

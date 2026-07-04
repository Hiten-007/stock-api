package org.stockmarket.stockapi.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CandleInterval {

    ONE_MINUTE("1m", 1),
    FIVE_MINUTES("5m", 5),
    FIFTEEN_MINUTES("15m", 15),
    ONE_HOUR("1h", 60),
    ONE_DAY("1d", 1440);

    private final String label;
    private final int minutes;

    public static CandleInterval fromLabel(String label) {
        for (CandleInterval interval : values()) {
            if (interval.label.equalsIgnoreCase(label)) {
                return interval;
            }
        }
        throw new IllegalArgumentException("Unsupported interval: " + label + ". Supported values: 1m, 5m, 15m, 1h, 1d");
    }
}

package com.thetagang.ibkr.model;

import java.time.LocalDate;

/**
 * A single historical OHLCV bar. Mirrors {@code ib_async.BarData}.
 *
 * @param date   the bar date
 * @param open   opening price
 * @param high   high price
 * @param low    low price
 * @param close  closing price
 * @param volume traded volume
 */
public record Bar(
        LocalDate date,
        double open,
        double high,
        double low,
        double close,
        double volume) {
}

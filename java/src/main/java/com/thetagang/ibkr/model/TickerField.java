package com.thetagang.ibkr.model;

import java.util.function.Predicate;

/**
 * A market-data field that a caller can wait for on a streaming {@link Ticker}.
 *
 * <p>Mirrors {@code thetagang.ibkr.TickerField}. Each field carries the readiness
 * predicate used when gathering required and optional fields for a contract.
 */
public enum TickerField {
    MIDPOINT(Ticker::hasMidpoint),
    MARKET_PRICE(Ticker::hasMarketPrice),
    GREEKS(Ticker::hasGreeks),
    OPEN_INTEREST(Ticker::hasOpenInterest);

    private final Predicate<Ticker> ready;

    TickerField(Predicate<Ticker> ready) {
        this.ready = ready;
    }

    /** Whether the given ticker has delivered this field. */
    public boolean isReady(Ticker ticker) {
        return ready.test(ticker);
    }
}

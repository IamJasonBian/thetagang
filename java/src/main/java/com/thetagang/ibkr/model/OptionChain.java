package com.thetagang.ibkr.model;

import java.util.List;

/**
 * Option chain parameters for an underlying, as returned by
 * {@code reqSecDefOptParams}. Mirrors {@code ib_async.OptionChain}.
 *
 * @param exchange          the exchange these parameters apply to
 * @param underlyingConId   contract id of the underlying
 * @param tradingClass      option trading class
 * @param multiplier        contract multiplier, e.g. {@code "100"}
 * @param expirations       available expirations in {@code YYYYMMDD} form
 * @param strikes           available strike prices
 */
public record OptionChain(
        String exchange,
        int underlyingConId,
        String tradingClass,
        String multiplier,
        List<String> expirations,
        List<Double> strikes) {

    public OptionChain {
        expirations = List.copyOf(expirations);
        strikes = List.copyOf(strikes);
    }
}

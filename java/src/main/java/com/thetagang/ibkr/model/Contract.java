package com.thetagang.ibkr.model;

/**
 * An IBKR contract describing a tradable instrument.
 *
 * <p>Mirrors the fields of {@code ib_async.Contract} that thetagang relies on. A
 * contract with a non-zero {@link #conId()} is considered "qualified" and ready to be
 * used for market data and orders.
 *
 * @param conId       IBKR contract id; {@code 0} until the contract has been qualified
 * @param symbol      underlying symbol, e.g. {@code "SPY"}
 * @param secType     security type, e.g. {@code "STK"}, {@code "OPT"}, {@code "IND"}
 * @param exchange    routing exchange, e.g. {@code "SMART"}
 * @param primaryExchange primary listing exchange, e.g. {@code "ARCA"}
 * @param currency    ISO currency code, e.g. {@code "USD"}
 * @param localSymbol broker-local symbol; often the OCC option symbol for options
 * @param right       option right: {@code "C"}/{@code "P"} for options, else empty
 * @param strike      option strike price; {@code 0.0} for non-options
 * @param lastTradeDateOrContractMonth expiry in {@code YYYYMMDD} form, else empty
 * @param multiplier  contract multiplier, e.g. {@code "100"} for equity options
 */
public record Contract(
        int conId,
        String symbol,
        String secType,
        String exchange,
        String primaryExchange,
        String currency,
        String localSymbol,
        String right,
        double strike,
        String lastTradeDateOrContractMonth,
        String multiplier) {

    /** Returns {@code true} once the contract has been qualified by IBKR. */
    public boolean isQualified() {
        return conId != 0;
    }

    /** Convenience constructor for a US-dollar SMART-routed stock. */
    public static Contract stock(String symbol, String exchange, String primaryExchange) {
        return new Contract(0, symbol, "STK", exchange, primaryExchange, "USD", "", "", 0.0, "", "");
    }

    /** Convenience constructor for a US-dollar index (e.g. SPX). */
    public static Contract index(String symbol, String exchange) {
        return new Contract(0, symbol, "IND", exchange, exchange, "USD", "", "", 0.0, "", "");
    }
}

package com.thetagang.ibkr.model;

/**
 * A live market data snapshot for a {@link Contract}. Mirrors the fields of
 * {@code ib_async.Ticker} that thetagang consumes.
 *
 * <p>Price fields are {@link Double#NaN} until IBKR delivers a tick; the various
 * {@code has*} helpers encode the "field is ready" predicates that thetagang waits on
 * (see {@code TickerField} and {@code IbkrClient.getTickerForContract}).
 *
 * @param contract         the contract this data is for
 * @param midpoint         midpoint of bid/ask, or NaN
 * @param marketPrice      last/close-derived market price, or NaN
 * @param greeks           model greeks, or {@code null} if not yet available
 * @param callOpenInterest open interest for calls, or NaN
 * @param putOpenInterest  open interest for puts, or NaN
 */
public record Ticker(
        Contract contract,
        double midpoint,
        double marketPrice,
        Greeks greeks,
        double callOpenInterest,
        double putOpenInterest) {

    /** Whether a usable midpoint price has arrived. */
    public boolean hasMidpoint() {
        return !Double.isNaN(midpoint);
    }

    /** Whether a usable market price has arrived. */
    public boolean hasMarketPrice() {
        return !Double.isNaN(marketPrice);
    }

    /** Whether model greeks (with a delta) have arrived. */
    public boolean hasGreeks() {
        return greeks != null && greeks.delta() != null && !Double.isNaN(greeks.delta());
    }

    /**
     * Whether the open-interest figure relevant to this contract's option right has
     * arrived. Puts use {@link #putOpenInterest()}, everything else uses
     * {@link #callOpenInterest()}, matching the Python implementation.
     */
    public boolean hasOpenInterest() {
        if (contract == null || contract.right() == null) {
            return false;
        }
        if (contract.right().startsWith("P")) {
            return !Double.isNaN(putOpenInterest);
        }
        return !Double.isNaN(callOpenInterest);
    }
}

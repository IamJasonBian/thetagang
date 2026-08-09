package com.thetagang.ibkr.model;

/**
 * Option model greeks. Mirrors {@code ib_async.OptionComputation}. A {@link Double}
 * field is {@code null} when IBKR has not yet computed it.
 *
 * @param impliedVol implied volatility
 * @param delta      option delta
 * @param gamma      option gamma
 * @param vega       option vega
 * @param theta      option theta
 * @param optPrice   model option price
 * @param undPrice   underlying price used for the computation
 */
public record Greeks(
        Double impliedVol,
        Double delta,
        Double gamma,
        Double vega,
        Double theta,
        Double optPrice,
        Double undPrice) {
}

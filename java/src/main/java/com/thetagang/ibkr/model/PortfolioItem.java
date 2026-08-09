package com.thetagang.ibkr.model;

/**
 * A portfolio line item with live valuation. Mirrors {@code ib_async.PortfolioItem}.
 *
 * @param account       the IBKR account id
 * @param contract      the held contract
 * @param position      signed position size (negative for short)
 * @param marketPrice   current market price per unit
 * @param marketValue   current market value of the position
 * @param averageCost   average cost per unit (per multiplier for options)
 * @param unrealizedPnl unrealized profit/loss
 * @param realizedPnl   realized profit/loss
 */
public record PortfolioItem(
        String account,
        Contract contract,
        double position,
        double marketPrice,
        double marketValue,
        double averageCost,
        double unrealizedPnl,
        double realizedPnl) {
}

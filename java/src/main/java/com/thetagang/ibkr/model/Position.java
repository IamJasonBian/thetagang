package com.thetagang.ibkr.model;

/**
 * An open position held in an account. Mirrors {@code ib_async.Position}.
 *
 * @param account   the IBKR account id
 * @param contract  the held contract
 * @param quantity  signed position size (negative for short)
 * @param avgCost   average cost per unit (per multiplier for options)
 */
public record Position(String account, Contract contract, double quantity, double avgCost) {
}

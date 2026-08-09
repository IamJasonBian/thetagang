package com.thetagang.ibkr.model;

/**
 * A single account summary value. Mirrors {@code ib_async.AccountValue}.
 *
 * <p>thetagang treats an account snapshot as "ready" once tags such as
 * {@code NetLiquidation}, {@code TotalCashValue}, and {@code BuyingPower} carry a
 * non-zero numeric value; see {@link #hasData()}.
 *
 * @param account  the IBKR account id
 * @param tag      the value tag, e.g. {@code "NetLiquidation"}
 * @param value    the raw string value as reported by IBKR
 * @param currency currency of the value, or empty
 */
public record AccountValue(String account, String tag, String value, String currency) {

    /** Whether this value carries a parseable, non-zero number. */
    public boolean hasData() {
        if (value == null || value.isEmpty()) {
            return false;
        }
        try {
            return Double.parseDouble(value) != 0.0;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}

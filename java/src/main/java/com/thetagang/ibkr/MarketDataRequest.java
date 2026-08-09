package com.thetagang.ibkr;

import com.thetagang.ibkr.model.TickerField;

import java.util.List;

/**
 * Describes which market-data fields a ticker request must and may wait for.
 *
 * <p>Required fields cause the request to fail (with a
 * {@link com.thetagang.ibkr.exception.RequiredFieldValidationException}) if they do not
 * arrive within the client timeout; optional fields only log a warning. Defaults match
 * the Python client: require {@link TickerField#MARKET_PRICE}, prefer
 * {@link TickerField#MIDPOINT}.
 *
 * @param genericTickList IBKR generic tick list string (e.g. {@code "101"} for open
 *                        interest), or empty
 * @param requiredFields  fields that must arrive
 * @param optionalFields  fields that are nice to have
 */
public record MarketDataRequest(
        String genericTickList,
        List<TickerField> requiredFields,
        List<TickerField> optionalFields) {

    public MarketDataRequest {
        requiredFields = List.copyOf(requiredFields);
        optionalFields = List.copyOf(optionalFields);
    }

    /** The thetagang default: require MARKET_PRICE, prefer MIDPOINT, no generic ticks. */
    public static MarketDataRequest defaults() {
        return new MarketDataRequest(
                "",
                List.of(TickerField.MARKET_PRICE),
                List.of(TickerField.MIDPOINT));
    }
}

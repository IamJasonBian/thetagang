package com.thetagang.ibkr;

import com.thetagang.ibkr.exception.RequiredFieldValidationException;
import com.thetagang.ibkr.model.Contract;
import com.thetagang.ibkr.model.Ticker;
import com.thetagang.ibkr.model.TickerField;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure validation of a resolved {@link Ticker} against a {@link MarketDataRequest}.
 *
 * <p>Extracted so the required/optional field policy can be unit-tested without a live
 * broker or event loop. Mirrors the check performed inside
 * {@code IBKR.get_ticker_for_contract}: missing required fields raise, missing optional
 * fields are reported for a warning.
 */
public final class TickerFieldValidator {

    private TickerFieldValidator() {
    }

    /**
     * Validates that all required fields on {@code request} are ready on {@code ticker}.
     *
     * @return the names of optional fields that were not ready (for the caller to log)
     * @throws RequiredFieldValidationException if any required field is not ready
     */
    public static List<String> validate(Ticker ticker, MarketDataRequest request) {
        List<String> missingRequired = notReady(ticker, request.requiredFields());
        if (!missingRequired.isEmpty()) {
            Contract contract = ticker.contract();
            String local = contract == null ? "<unknown>" : contract.localSymbol();
            throw new RequiredFieldValidationException(
                    "Required fields timed out for " + local + ": " + String.join(", ", missingRequired));
        }
        return notReady(ticker, request.optionalFields());
    }

    private static List<String> notReady(Ticker ticker, List<TickerField> fields) {
        List<String> missing = new ArrayList<>();
        for (TickerField field : fields) {
            if (!field.isReady(ticker)) {
                missing.add(field.name());
            }
        }
        return missing;
    }
}

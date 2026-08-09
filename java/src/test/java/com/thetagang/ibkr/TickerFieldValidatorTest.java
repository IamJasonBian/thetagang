package com.thetagang.ibkr;

import com.thetagang.ibkr.exception.RequiredFieldValidationException;
import com.thetagang.ibkr.model.Contract;
import com.thetagang.ibkr.model.Greeks;
import com.thetagang.ibkr.model.Ticker;
import com.thetagang.ibkr.model.TickerField;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TickerFieldValidatorTest {

    private static Contract callContract() {
        return new Contract(1, "SPY", "OPT", "SMART", "ARCA", "USD", "SPY  240101C", "C", 500.0, "20240101", "100");
    }

    @Test
    void passesWhenRequiredPresentReportsMissingOptional() {
        Ticker ticker = new Ticker(callContract(), Double.NaN, 501.2, null, Double.NaN, Double.NaN);
        MarketDataRequest request = new MarketDataRequest(
                "", List.of(TickerField.MARKET_PRICE), List.of(TickerField.MIDPOINT));

        List<String> missingOptional = TickerFieldValidator.validate(ticker, request);

        assertEquals(List.of("MIDPOINT"), missingOptional);
    }

    @Test
    void throwsWhenRequiredFieldMissing() {
        Ticker ticker = new Ticker(callContract(), 500.0, Double.NaN, null, Double.NaN, Double.NaN);
        MarketDataRequest request = new MarketDataRequest(
                "", List.of(TickerField.MARKET_PRICE), List.of());

        RequiredFieldValidationException ex = assertThrows(
                RequiredFieldValidationException.class,
                () -> TickerFieldValidator.validate(ticker, request));
        assertTrue(ex.getMessage().contains("MARKET_PRICE"));
        assertTrue(ex.getMessage().contains("SPY  240101C"));
    }

    @Test
    void openInterestReadinessDependsOnOptionRight() {
        Contract put = new Contract(2, "SPY", "OPT", "SMART", "ARCA", "USD", "SPY  240101P", "P", 500.0, "20240101", "100");
        // Put ticker with put OI present but call OI missing -> ready.
        Ticker putTicker = new Ticker(put, 1.0, 1.0, null, Double.NaN, 1234.0);
        assertTrue(putTicker.hasOpenInterest());

        Ticker callTicker = new Ticker(callContract(), 1.0, 1.0, null, Double.NaN, 1234.0);
        assertTrue(!callTicker.hasOpenInterest());
    }

    @Test
    void greeksReadyOnlyWithDelta() {
        Greeks withDelta = new Greeks(0.2, -0.3, 0.01, 0.1, -0.05, 1.2, 500.0);
        Ticker ticker = new Ticker(callContract(), 1.0, 1.0, withDelta, Double.NaN, Double.NaN);
        assertTrue(ticker.hasGreeks());

        Greeks noDelta = new Greeks(0.2, null, 0.01, 0.1, -0.05, 1.2, 500.0);
        Ticker ticker2 = new Ticker(callContract(), 1.0, 1.0, noDelta, Double.NaN, Double.NaN);
        assertTrue(!ticker2.hasGreeks());
    }
}

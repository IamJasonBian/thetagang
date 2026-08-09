package com.thetagang.ibkr;

import com.thetagang.ibkr.exception.IbkrRequestTimeoutException;
import com.thetagang.ibkr.model.AccountValue;
import com.thetagang.ibkr.model.Contract;
import com.thetagang.ibkr.model.Order;
import com.thetagang.ibkr.model.Ticker;
import com.thetagang.ibkr.model.Trade;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryIbkrClientTest {

    @Test
    void connectAndClose() {
        try (InMemoryIbkrClient client = new InMemoryIbkrClient()) {
            client.connect("127.0.0.1", 7497, 1).join();
            assertTrue(client.isConnected());
        }
    }

    @Test
    void refreshAccountUpdatesFailsWhenSnapshotEmpty() {
        InMemoryIbkrClient client = new InMemoryIbkrClient();
        client.seedAccountValues("DU1", List.of(new AccountValue("DU1", "NetLiquidation", "0", "USD")));

        ExecutionException ex = assertThrows(
                ExecutionException.class,
                () -> client.refreshAccountUpdates("DU1").get());
        assertTrue(ex.getCause() instanceof IbkrRequestTimeoutException);
    }

    @Test
    void refreshAccountUpdatesSucceedsWhenPopulated() {
        InMemoryIbkrClient client = new InMemoryIbkrClient();
        client.seedAccountValues("DU1", List.of(new AccountValue("DU1", "NetLiquidation", "125000.50", "USD")));
        client.refreshAccountUpdates("DU1").join();
    }

    @Test
    void placeAndCancelOrderTracksOpenTrades() {
        InMemoryIbkrClient client = new InMemoryIbkrClient();
        Contract spy = Contract.stock("SPY", "SMART", "ARCA");

        Trade trade = client.placeOrder(spy, Order.limit("BUY", 100, 500.0));
        assertEquals(1, client.openTrades().size());
        assertTrue(trade.order().orderId() > 0);
        assertFalse(trade.isDone());

        client.cancelOrder(trade.order());
        assertTrue(client.openTrades().isEmpty());
    }

    @Test
    void getTickerForContractHonorsRequiredFields() throws Exception {
        InMemoryIbkrClient client = new InMemoryIbkrClient();
        Contract spy = new Contract(42, "SPY", "STK", "SMART", "ARCA", "USD", "SPY", "", 0.0, "", "");
        client.seedTicker(new Ticker(spy, 500.1, 500.2, null, Double.NaN, Double.NaN));

        Ticker resolved = client.getTickerForContract(spy, MarketDataRequest.defaults()).get();
        assertEquals(500.2, resolved.marketPrice());
    }

    @Test
    void setMarketDataType() {
        InMemoryIbkrClient client = new InMemoryIbkrClient();
        client.setMarketDataType(3);
        assertEquals(3, client.marketDataType());
    }
}

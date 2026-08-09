package com.thetagang.ibkr;

import com.thetagang.ibkr.model.AccountValue;
import com.thetagang.ibkr.model.Bar;
import com.thetagang.ibkr.model.Contract;
import com.thetagang.ibkr.model.Fill;
import com.thetagang.ibkr.model.OptionChain;
import com.thetagang.ibkr.model.Order;
import com.thetagang.ibkr.model.PortfolioItem;
import com.thetagang.ibkr.model.Position;
import com.thetagang.ibkr.model.Ticker;
import com.thetagang.ibkr.model.Trade;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A broker-agnostic interface to Interactive Brokers, modelled on thetagang's Python
 * IBKR client ({@code thetagang/ibkr.py}).
 *
 * <p>Operations that map to a blocking IBKR request/response are asynchronous and return
 * a {@link CompletableFuture}; operations that read already-cached state (portfolio,
 * positions, open trades) are synchronous, matching the Python client's split between
 * {@code *Async} calls and cached accessors. Implementations should complete futures
 * exceptionally with {@link com.thetagang.ibkr.exception.IbkrRequestTimeoutException}
 * when a request exceeds the configured wait time.
 *
 * <p>This interface is intentionally transport-free: bind it to the official TWS API
 * ({@code com.ib.client.EClient}/{@code EWrapper}) for live trading, or to an in-memory
 * fake for tests.
 */
public interface IbkrClient extends AutoCloseable {

    // ------------------------------------------------------------------
    // Connection lifecycle
    // ------------------------------------------------------------------

    /**
     * Establishes a session with TWS/Gateway.
     *
     * @param host      gateway host, e.g. {@code "127.0.0.1"}
     * @param port      gateway API port, e.g. {@code 7497} (paper) or {@code 7496} (live)
     * @param clientId  a unique client id for this connection
     * @return a future that completes once the API session is ready
     */
    CompletableFuture<Void> connect(String host, int port, int clientId);

    /** Whether the client currently holds a live API session. */
    boolean isConnected();

    /** Disconnects the API session. */
    @Override
    void close();

    // ------------------------------------------------------------------
    // Account & portfolio (cached reads + refresh)
    // ------------------------------------------------------------------

    /** Cached portfolio items for an account. */
    List<PortfolioItem> portfolio(String account);

    /** Cached positions for an account. */
    List<Position> positions(String account);

    /** Requests a fresh account summary from IBKR. */
    CompletableFuture<List<AccountValue>> accountSummary(String account);

    /**
     * Subscribes to account updates and waits until the account snapshot is populated
     * with usable values, short-circuiting if it is already ready.
     */
    CompletableFuture<Void> refreshAccountUpdates(String account);

    /** Requests a fresh positions snapshot across all accounts. */
    CompletableFuture<List<Position>> refreshPositions();

    // ------------------------------------------------------------------
    // Reference & historical data
    // ------------------------------------------------------------------

    /**
     * Qualifies contracts, filling in {@code conId} and other fields. Unqualifiable
     * contracts are dropped from the result.
     */
    CompletableFuture<List<Contract>> qualifyContracts(Contract... contracts);

    /** Requests option chain parameters for the given underlying contract. */
    CompletableFuture<List<OptionChain>> getChainsForContract(Contract contract);

    /** Requests daily historical TRADES bars for the given duration (e.g. {@code "20 D"}). */
    CompletableFuture<List<Bar>> requestHistoricalData(Contract contract, String duration);

    /** Requests recent execution fills, optionally filtered by client/account/symbol. */
    CompletableFuture<List<Fill>> requestExecutions(ExecutionFilter filter);

    /**
     * Sets the market data type for subsequent requests: 1=live, 2=frozen, 3=delayed,
     * 4=delayed-frozen.
     */
    void setMarketDataType(int dataType);

    // ------------------------------------------------------------------
    // Market data streaming
    // ------------------------------------------------------------------

    /**
     * Resolves a ticker for a stock (falling back to an index for symbols such as SPX),
     * waiting for the request's required and optional fields.
     */
    CompletableFuture<Ticker> getTickerForStock(
            String symbol,
            String primaryExchange,
            String orderExchange,
            MarketDataRequest request);

    /** Resolves a ticker for a single qualified/qualifiable contract. */
    CompletableFuture<Ticker> getTickerForContract(Contract contract, MarketDataRequest request);

    /** Resolves tickers for a batch of contracts concurrently. */
    CompletableFuture<List<Ticker>> getTickersForContracts(
            String underlyingSymbol, List<Contract> contracts, MarketDataRequest request);

    // ------------------------------------------------------------------
    // Orders
    // ------------------------------------------------------------------

    /** Currently open trades known to the client. */
    List<Trade> openTrades();

    /** Places an order and returns the resulting trade handle. */
    Trade placeOrder(Contract contract, Order order);

    /** Requests cancellation of an order. */
    void cancelOrder(Order order);

    /**
     * Waits until every trade has moved past the pending/pre-submitted stage, failing if
     * any does not within {@code timeoutSeconds}.
     */
    CompletableFuture<Void> waitForSubmittingOrders(List<Trade> trades, int timeoutSeconds);

    /**
     * Waits until every trade reaches a terminal state, returning the trades that were
     * still working when the timeout elapsed (empty if all completed).
     */
    CompletableFuture<List<Trade>> waitForOrdersComplete(List<Trade> trades, int timeoutSeconds);

    /**
     * A filter for {@link #requestExecutions(ExecutionFilter)}. Any field left blank
     * ({@code 0} for {@code clientId}) is treated as a wildcard.
     *
     * @param clientId API client id, or {@code 0} for any
     * @param account  account id, or empty for any
     * @param symbol   symbol, or empty for any
     */
    record ExecutionFilter(int clientId, String account, String symbol) {
        /** A filter that matches all executions. */
        public static ExecutionFilter all() {
            return new ExecutionFilter(0, "", "");
        }
    }
}

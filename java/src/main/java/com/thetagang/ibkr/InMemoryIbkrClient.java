package com.thetagang.ibkr;

import com.thetagang.ibkr.exception.IbkrRequestTimeoutException;
import com.thetagang.ibkr.model.AccountValue;
import com.thetagang.ibkr.model.Bar;
import com.thetagang.ibkr.model.Contract;
import com.thetagang.ibkr.model.Fill;
import com.thetagang.ibkr.model.OptionChain;
import com.thetagang.ibkr.model.Order;
import com.thetagang.ibkr.model.OrderStatus;
import com.thetagang.ibkr.model.PortfolioItem;
import com.thetagang.ibkr.model.Position;
import com.thetagang.ibkr.model.Ticker;
import com.thetagang.ibkr.model.Trade;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * An in-memory {@link IbkrClient} for tests and local development. Nothing here talks to
 * a real broker: state is seeded via the {@code seed*} methods and returned as-is.
 *
 * <p>This is not a trading implementation — it exists to exercise the interface and the
 * pure helpers ({@link TickerFieldValidator}) without TWS. Swap it for a TWS-backed
 * implementation for live use.
 */
public final class InMemoryIbkrClient implements IbkrClient {

    private final Map<String, List<PortfolioItem>> portfolios = new ConcurrentHashMap<>();
    private final Map<String, List<Position>> positions = new ConcurrentHashMap<>();
    private final Map<String, List<AccountValue>> accountValues = new ConcurrentHashMap<>();
    private final Map<Integer, Ticker> tickersByConId = new ConcurrentHashMap<>();
    private final List<Trade> openTrades = new ArrayList<>();
    private final AtomicInteger nextOrderId = new AtomicInteger(1);

    private boolean connected;
    private int marketDataType = 1;

    // --- seeding helpers (test setup) ---

    public void seedPortfolio(String account, List<PortfolioItem> items) {
        portfolios.put(account, List.copyOf(items));
    }

    public void seedPositions(String account, List<Position> items) {
        positions.put(account, List.copyOf(items));
    }

    public void seedAccountValues(String account, List<AccountValue> values) {
        accountValues.put(account, List.copyOf(values));
    }

    public void seedTicker(Ticker ticker) {
        tickersByConId.put(ticker.contract().conId(), ticker);
    }

    public int marketDataType() {
        return marketDataType;
    }

    // --- IbkrClient ---

    @Override
    public CompletableFuture<Void> connect(String host, int port, int clientId) {
        connected = true;
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public void close() {
        connected = false;
    }

    @Override
    public List<PortfolioItem> portfolio(String account) {
        return portfolios.getOrDefault(account, List.of());
    }

    @Override
    public List<Position> positions(String account) {
        return positions.getOrDefault(account, List.of());
    }

    @Override
    public CompletableFuture<List<AccountValue>> accountSummary(String account) {
        return CompletableFuture.completedFuture(accountValues.getOrDefault(account, List.of()));
    }

    @Override
    public CompletableFuture<Void> refreshAccountUpdates(String account) {
        boolean ready = accountValues.getOrDefault(account, List.of()).stream()
                .anyMatch(AccountValue::hasData);
        if (!ready) {
            return CompletableFuture.failedFuture(
                    new IbkrRequestTimeoutException("account updates (no usable account values)", 0));
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<List<Position>> refreshPositions() {
        List<Position> all = new ArrayList<>();
        positions.values().forEach(all::addAll);
        return CompletableFuture.completedFuture(all);
    }

    @Override
    public CompletableFuture<List<Contract>> qualifyContracts(Contract... contracts) {
        return CompletableFuture.completedFuture(List.of(contracts));
    }

    @Override
    public CompletableFuture<List<OptionChain>> getChainsForContract(Contract contract) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletableFuture<List<Bar>> requestHistoricalData(Contract contract, String duration) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public CompletableFuture<List<Fill>> requestExecutions(ExecutionFilter filter) {
        return CompletableFuture.completedFuture(List.of());
    }

    @Override
    public void setMarketDataType(int dataType) {
        this.marketDataType = dataType;
    }

    @Override
    public CompletableFuture<Ticker> getTickerForStock(
            String symbol, String primaryExchange, String orderExchange, MarketDataRequest request) {
        return tickersByConId.values().stream()
                .filter(t -> symbol.equals(t.contract().symbol()))
                .findFirst()
                .map(t -> resolve(t, request))
                .orElseGet(() -> CompletableFuture.failedFuture(
                        new IbkrRequestTimeoutException("ticker for " + symbol, 0)));
    }

    @Override
    public CompletableFuture<Ticker> getTickerForContract(Contract contract, MarketDataRequest request) {
        Ticker ticker = tickersByConId.get(contract.conId());
        if (ticker == null) {
            return CompletableFuture.failedFuture(
                    new IbkrRequestTimeoutException("ticker for conId " + contract.conId(), 0));
        }
        return resolve(ticker, request);
    }

    @Override
    public CompletableFuture<List<Ticker>> getTickersForContracts(
            String underlyingSymbol, List<Contract> contracts, MarketDataRequest request) {
        List<CompletableFuture<Ticker>> futures = new ArrayList<>();
        for (Contract contract : contracts) {
            futures.add(getTickerForContract(contract, request));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream().map(CompletableFuture::join).toList());
    }

    private CompletableFuture<Ticker> resolve(Ticker ticker, MarketDataRequest request) {
        try {
            TickerFieldValidator.validate(ticker, request);
            return CompletableFuture.completedFuture(ticker);
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    @Override
    public List<Trade> openTrades() {
        return List.copyOf(openTrades);
    }

    @Override
    public Trade placeOrder(Contract contract, Order order) {
        Order withId = new Order(
                nextOrderId.getAndIncrement(),
                order.action(),
                order.orderType(),
                order.totalQuantity(),
                order.limitPrice(),
                order.tif());
        Trade trade = new Trade(contract, withId, new OrderStatus("PendingSubmit", 0, order.totalQuantity()));
        openTrades.add(trade);
        return trade;
    }

    @Override
    public void cancelOrder(Order order) {
        openTrades.removeIf(t -> t.order().orderId() == order.orderId());
    }

    @Override
    public CompletableFuture<Void> waitForSubmittingOrders(List<Trade> trades, int timeoutSeconds) {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<List<Trade>> waitForOrdersComplete(List<Trade> trades, int timeoutSeconds) {
        return CompletableFuture.completedFuture(List.of());
    }
}

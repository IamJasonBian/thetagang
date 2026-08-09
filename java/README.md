# IBKR Java Interface

A Java interface for Interactive Brokers, mirroring the async surface of thetagang's
Python IBKR client ([`thetagang/ibkr.py`](../thetagang/ibkr.py)).

This module is a **starting point**: it defines a broker-agnostic contract
([`IbkrClient`](src/main/java/com/thetagang/ibkr/IbkrClient.java)), immutable domain
models, and an in-memory fake for tests. It does **not** yet ship a live TWS binding —
that is the intended next step (see below).

## Layout

```
java/
├── pom.xml
└── src
    ├── main/java/com/thetagang/ibkr
    │   ├── IbkrClient.java            # the interface (account, data, orders)
    │   ├── MarketDataRequest.java     # required/optional field spec
    │   ├── TickerFieldValidator.java  # pure required/optional field policy
    │   ├── InMemoryIbkrClient.java    # test/dev fake implementation
    │   ├── exception/                 # timeout + required-field errors
    │   └── model/                     # Contract, Order, Trade, Ticker, ...
    └── test/java/com/thetagang/ibkr   # JUnit 5 tests
```

## Design

The interface follows the same request/response split as the Python client:

- **Async** (`CompletableFuture`) for operations that map to a blocking IBKR
  request — `accountSummary`, `qualifyContracts`, `requestHistoricalData`, the
  `getTicker*` calls, and the order-wait helpers. Requests that exceed the configured
  wait time complete exceptionally with `IbkrRequestTimeoutException`.
- **Synchronous** for reads of already-cached state — `portfolio`, `positions`,
  `openTrades`, `placeOrder`, `cancelOrder`.

Market-data readiness is modelled with `TickerField` (MIDPOINT, MARKET_PRICE, GREEKS,
OPEN_INTEREST) and validated by `TickerFieldValidator`, which reproduces the
Python behaviour: a missing **required** field raises, a missing **optional** field is
returned to the caller to log.

## Build & test

```bash
cd java
mvn test
```

## Mapping to the Python client

| Python (`thetagang/ibkr.py`)        | Java (`IbkrClient`)                     |
| ----------------------------------- | --------------------------------------- |
| `portfolio` / `positions`           | `portfolio` / `positions`               |
| `account_summary`                   | `accountSummary`                        |
| `refresh_account_updates`           | `refreshAccountUpdates`                 |
| `refresh_positions`                 | `refreshPositions`                      |
| `qualify_contracts`                 | `qualifyContracts`                      |
| `get_chains_for_contract`           | `getChainsForContract`                  |
| `request_historical_data`           | `requestHistoricalData`                 |
| `request_executions`                | `requestExecutions`                     |
| `set_market_data_type`              | `setMarketDataType`                     |
| `get_ticker_for_stock`              | `getTickerForStock`                     |
| `get_ticker_for_contract`           | `getTickerForContract`                  |
| `get_tickers_for_contracts`         | `getTickersForContracts`                |
| `open_trades` / `place_order`       | `openTrades` / `placeOrder`             |
| `cancel_order`                      | `cancelOrder`                           |
| `wait_for_submitting_orders`        | `waitForSubmittingOrders`               |
| `wait_for_orders_complete`          | `waitForOrdersComplete`                 |

## Next steps

1. Add a TWS-backed implementation (`TwsIbkrClient`) binding `IbkrClient` to the
   official `com.ib.client` `EClient`/`EWrapper`, translating callbacks into the
   `CompletableFuture`s and streaming ticker updates this interface expects.
2. Port the streaming wait loops (`__ticker_wait_for_condition__`,
   `__trade_wait_for_condition__`) against the TWS event callbacks.
3. Wire timeouts to a shared, configurable `api_response_wait_time`.

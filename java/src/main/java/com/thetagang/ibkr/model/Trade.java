package com.thetagang.ibkr.model;

/**
 * The result of placing an {@link Order}, pairing it with its {@link Contract} and the
 * latest {@link OrderStatus}. Mirrors {@code ib_async.Trade}.
 *
 * @param contract    the contract the order was placed against
 * @param order       the submitted order
 * @param orderStatus the current status snapshot
 */
public record Trade(Contract contract, Order order, OrderStatus orderStatus) {

    /** Whether the underlying order has reached a terminal state. */
    public boolean isDone() {
        return orderStatus.isDone();
    }

    /** Returns a copy of this trade with an updated status. */
    public Trade withStatus(OrderStatus newStatus) {
        return new Trade(contract, order, newStatus);
    }
}

package com.thetagang.ibkr.model;

/**
 * An order to be placed against a {@link Contract}.
 *
 * <p>Mirrors the subset of {@code ib_async.Order} / {@code LimitOrder} that thetagang
 * uses. thetagang places limit orders exclusively, so {@link #limitPrice()} is the
 * price field; {@code null} indicates a non-limit order type.
 *
 * @param orderId       IBKR order id; {@code 0} until assigned by the broker
 * @param action        {@code "BUY"} or {@code "SELL"}
 * @param orderType     order type, e.g. {@code "LMT"} or {@code "MKT"}
 * @param totalQuantity number of contracts/shares
 * @param limitPrice    limit price, or {@code null} for non-limit orders
 * @param tif           time in force, e.g. {@code "DAY"} or {@code "GTC"}
 */
public record Order(
        int orderId,
        String action,
        String orderType,
        double totalQuantity,
        Double limitPrice,
        String tif) {

    /** Creates a DAY limit order. */
    public static Order limit(String action, double totalQuantity, double limitPrice) {
        return new Order(0, action, "LMT", totalQuantity, limitPrice, "DAY");
    }
}

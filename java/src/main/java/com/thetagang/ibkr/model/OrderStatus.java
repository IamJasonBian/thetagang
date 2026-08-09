package com.thetagang.ibkr.model;

import java.util.Set;

/**
 * Snapshot of an order's lifecycle at the broker.
 *
 * @param status    IBKR status string, e.g. {@code "PendingSubmit"}, {@code "Submitted"},
 *                  {@code "Filled"}, {@code "Cancelled"}
 * @param filled    quantity filled so far
 * @param remaining quantity still working
 */
public record OrderStatus(String status, double filled, double remaining) {

    private static final Set<String> ACTIVE_PRE_SUBMIT = Set.of("PendingSubmit", "PreSubmitted");
    private static final Set<String> DONE = Set.of("Filled", "Cancelled", "ApiCancelled", "Inactive");

    /** Whether the order has been accepted past the pending/pre-submitted stage. */
    public boolean isSubmitted() {
        return !ACTIVE_PRE_SUBMIT.contains(status);
    }

    /** Whether the order has reached a terminal state (filled or cancelled). */
    public boolean isDone() {
        return DONE.contains(status);
    }
}

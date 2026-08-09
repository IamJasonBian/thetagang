package com.thetagang.ibkr.model;

import java.time.Instant;

/**
 * An execution report for a (partial) fill. Mirrors {@code ib_async.Fill}.
 *
 * @param contract    the executed contract
 * @param execId      unique IBKR execution id
 * @param time        execution timestamp
 * @param side        {@code "BOT"} or {@code "SLD"}
 * @param shares      number of shares/contracts executed
 * @param price       execution price
 * @param commission  commission charged, or {@code 0.0} if not yet reported
 */
public record Fill(
        Contract contract,
        String execId,
        Instant time,
        String side,
        double shares,
        double price,
        double commission) {
}

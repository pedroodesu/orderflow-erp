package io.github.pedroodesu.orderflow.ledger;

/** One account of the chart of accounts. */
public record GlAccount(String accountCode, String name, String accountType) {
}

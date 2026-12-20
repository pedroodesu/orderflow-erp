package io.github.pedroodesu.orderflow.ledger;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One line of a journal entry, with its entry data and account. */
public record JournalLine(
        String entryNumber,
        LocalDate entryDate,
        String description,
        String sourceType,
        String accountCode,
        String accountName,
        BigDecimal debit,
        BigDecimal credit) {
}

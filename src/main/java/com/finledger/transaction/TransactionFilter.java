package com.finledger.transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionFilter(
        Long accountId,
        TransactionType type,
        Long categoryId,
        Instant fromDate,
        Instant toDate,
        BigDecimal minAmount,
        BigDecimal maxAmount
) {
}

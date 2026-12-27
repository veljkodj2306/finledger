package com.finledger.transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        Long id,
        Long fromAccountId,
        Long toAccountId,
        Long categoryId,
        BigDecimal amount,
        TransactionType type,
        TransactionStatus status,
        String description,
        Instant createdAt
) {
    public static TransactionResponse from(Transaction transaction) {

        Long fromAccountId = transaction.getFromAccount() != null ? transaction.getFromAccount().getId() : null;
        Long toAccountId = transaction.getToAccount() != null ? transaction.getToAccount().getId() : null;
        Long categoryId = transaction.getCategory() != null ? transaction.getCategory().getId() : null;


        return new TransactionResponse(transaction.getId(), fromAccountId, toAccountId,
                categoryId, transaction.getAmount(), transaction.getType(), transaction.getStatus(),
                transaction.getDescription(), transaction.getCreatedAt());
    }
}

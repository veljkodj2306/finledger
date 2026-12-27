package com.finledger.transaction;

import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;

public final class TransactionSpecifications {


    private TransactionSpecifications() {

    }


    public static Specification<Transaction> hasOwnerId(Long ownerId) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("user").get("id"), ownerId);
    }


    public static Specification<Transaction> hasAccountId(Long accountId) {

        return (root, query, criteriaBuilder) -> criteriaBuilder.or(
                criteriaBuilder.equal(root.get("fromAccount").get("id"), accountId),
                criteriaBuilder.equal(root.get("toAccount").get("id"), accountId)
        );
    }

    public static Specification<Transaction> hasType(TransactionType type) {
        return (root, query, criteriaBuilder)
                -> criteriaBuilder.equal(root.get("type"), type);
    }


    public static Specification<Transaction> hasCategoryId(Long categoryId) {
        return (root, query, criteriaBuilder)
                -> criteriaBuilder.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Transaction> createdFrom(Instant fromDate) {

        return (root, query, criteriaBuilder)
                -> criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), fromDate);
    }


    public static Specification<Transaction> createdTo(Instant toDate) {
        return (root, query, criteriaBuilder)
                -> criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), toDate);

    }


    public static Specification<Transaction> minAmount(BigDecimal min) {
        return (root, query, criteriaBuilder)
                -> criteriaBuilder.greaterThanOrEqualTo(root.get("amount"), min);
    }


    public static Specification<Transaction> maxAmount(BigDecimal max) {
        return (root, query, criteriaBuilder)
                -> criteriaBuilder.lessThanOrEqualTo(root.get("amount"), max);
    }


}

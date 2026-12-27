package com.finledger.transaction;


import com.finledger.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {


    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody DepositRequest request) {

        TransactionResponse response = transactionService.deposit(user.id(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/withdrawal")
    public ResponseEntity<TransactionResponse> withdraw(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody WithdrawalRequest request) {

        TransactionResponse response = transactionService.withdraw(user.id(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);

    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> findById(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {

        TransactionResponse response = transactionService.findById(id, user.id());

        return ResponseEntity.status(HttpStatus.OK).body(response);

    }

    @GetMapping
    public PageResponse<TransactionResponse> findAll(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @PageableDefault(size = 20) Pageable pageable
    ) {

        TransactionFilter filter = new TransactionFilter(accountId, type, categoryId, fromDate, toDate, minAmount, maxAmount);

        return transactionService.findAll(user.id(), filter, pageable);

    }


}

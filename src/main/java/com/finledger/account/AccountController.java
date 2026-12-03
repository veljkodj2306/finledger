package com.finledger.account;


import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private static final Long DEMO_USER_ID = 1L;

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }


    @GetMapping
    public List<AccountResponse> findAll() {
        return accountService.findAllByOwner(DEMO_USER_ID);

    }

    @GetMapping("/{id}")
    public AccountResponse findById(@PathVariable Long id) {

        return accountService.findById(id, DEMO_USER_ID);

    }


    @PatchMapping("/{id}/close")
    public AccountResponse closeAccount(@PathVariable Long id) {
        return accountService.close(id, DEMO_USER_ID);
    }


    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.create(DEMO_USER_ID, request));

    }


}

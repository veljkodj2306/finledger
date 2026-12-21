package com.finledger.account;


import com.finledger.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {


    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }


    @GetMapping
    public List<AccountResponse> findAll(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accountService.findAllByOwner(currentUser.id());

    }

    @GetMapping("/{id}")
    public AccountResponse findById(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return accountService.findById(id, currentUser.id());

    }


    @PatchMapping("/{id}/close")
    public AccountResponse closeAccount(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return accountService.close(id, currentUser.id());
    }


    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request,
                                                  @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.create(currentUser.id(), request));

    }


}

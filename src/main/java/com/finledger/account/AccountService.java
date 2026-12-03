package com.finledger.account;


import com.finledger.exception.ResourceNotFoundException;
import com.finledger.user.User;
import com.finledger.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }


    public List<AccountResponse> findAllByOwner(Long ownerId) {
        return accountRepository.findAllByUserId(ownerId)
                .stream().map(AccountResponse::from).toList();
    }


    public AccountResponse findById(Long id, Long ownerId) {
        return AccountResponse.from(accountRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account with id: " + id + " not found!")));
    }


    @Transactional
    public AccountResponse create(Long ownerId, CreateAccountRequest request) {

        User user = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User with id " + ownerId + " not found"));

        String accountNumber = this.generateAccountNumber();

        Account saved = accountRepository.save(new Account(user, accountNumber, request.currency()));

        return AccountResponse.from(saved);

    }


    @Transactional
    public AccountResponse close(Long id, Long ownerId) {
        Account acc = accountRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account with id: " + id + " not found!"));

        acc.close();
        return AccountResponse.from(acc);

    }

    private String generateAccountNumber() {
        return "FL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }


}

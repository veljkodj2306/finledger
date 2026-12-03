package com.finledger.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findAllByUserId(Long userId);
    Optional<Account> findByIdAndUserId(Long id, Long userId);

    
}

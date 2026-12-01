package com.finledger.budget;

import com.finledger.account.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findAllByUserIdAndMonthYear(Long userId, String monthYear);
}

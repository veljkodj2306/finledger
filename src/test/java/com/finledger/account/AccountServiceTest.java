package com.finledger.account;


import com.finledger.exception.BusinessRuleException;
import com.finledger.exception.ResourceNotFoundException;
import com.finledger.user.User;
import com.finledger.user.UserRepository;
import com.finledger.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void close_shouldMarkAccountAsClosed_whenBalanceIsZero() {

        User owner = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(owner, "FL-1234567890ABCDEF", "EUR");
        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));

        AccountResponse response = accountService.close(10L, 1L);

        assertThat(response.status()).isEqualTo(AccountStatus.CLOSED);
    }

    @Test
    void close_shouldThrowBusinessRuleException_whenBalanceIsPositive() {
        User owner = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(owner, "FL-1234567890ABCDEF", "EUR");

        ReflectionTestUtils.setField(account, "balance", new BigDecimal("100.00"));

        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.close(10L, 1L)).isInstanceOf(BusinessRuleException.class);

    }


    @Test
    void close_shouldThrowBusinessRuleException_whenAlreadyClosed() {
        User owner = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(owner, "FL-1234567890ABCDEF", "EUR");

        account.close();
        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.close(10L, 1L)).isInstanceOf(BusinessRuleException.class);

    }

    @Test
    void findById_shouldThrowResourceNotFoundException_whenAccountNotOwnedByUser() {

        when(accountRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.findById(10L, 1L)).isInstanceOf(ResourceNotFoundException.class);

    }


}

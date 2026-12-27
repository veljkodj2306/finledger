package com.finledger.transaction;


import com.finledger.account.Account;
import com.finledger.account.AccountRepository;
import com.finledger.category.Category;
import com.finledger.category.CategoryRepository;
import com.finledger.category.CategoryType;
import com.finledger.exception.BusinessRuleException;
import com.finledger.exception.ResourceNotFoundException;
import com.finledger.user.User;
import com.finledger.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private TransactionService transactionService;


    @Test
    void deposit_shouldIncreaseBalanceAndSaveTransaction_whenRequestIsValid() {

        Long ownerId = 5L;
        User user = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(user, "FL-1234567890ABCDEF", "EUR");
        Category category = new Category("testName", CategoryType.INCOME);

        ReflectionTestUtils.setField(account, "id", 1L);
        ReflectionTestUtils.setField(category, "id", 10L);

        DepositRequest request = new DepositRequest(account.getId(), new BigDecimal("100.00"), category.getId(), "description");


        when(accountRepository.findByIdAndUserId(request.accountId(), ownerId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(request.categoryId())).thenReturn(Optional.of(category));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));


        TransactionResponse response = transactionService.deposit(ownerId, request);


        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(response.fromAccountId()).isNull();
        assertThat(response.toAccountId()).isEqualTo(account.getId());
        assertThat(response.categoryId()).isEqualTo(category.getId());
        assertThat(response.amount()).isEqualByComparingTo("100.00");

    }


    @Test
    void deposit_shouldThrowBusinessRuleException_whenCategoryTypeIsExpense() {

        Long ownerId = 5L;
        User user = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(user, "FL-1234567890ABCDEF", "EUR");
        Category category = new Category("testName", CategoryType.EXPENSE);

        ReflectionTestUtils.setField(account, "id", 1L);
        ReflectionTestUtils.setField(category, "id", 10L);

        DepositRequest request = new DepositRequest(account.getId(), new BigDecimal("100.00"), category.getId(), "description");

        when(accountRepository.findByIdAndUserId(request.accountId(), ownerId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(request.categoryId())).thenReturn(Optional.of(category));


        assertThatThrownBy(() -> transactionService.deposit(ownerId, request)).isInstanceOf(BusinessRuleException.class);
        verify(transactionRepository, never()).save(any());

    }

    @Test
    void deposit_shouldThrowResourceNotFoundException_whenAccountNotOwnedByUser() {

        Long ownerId = 5L;
        DepositRequest request = new DepositRequest(1L, new BigDecimal("100.00"), null, "description");

        when(accountRepository.findByIdAndUserId(request.accountId(), ownerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.deposit(ownerId, request)).isInstanceOf(ResourceNotFoundException.class);
        verify(transactionRepository, never()).save(any());

    }


    @Test
    void withdraw_shouldDecreaseBalanceAndSaveTransaction_whenBalanceIsSufficient() {

        Long ownerId = 5L;
        User user = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(user, "FL-1234567890ABCDEF", "EUR");
        ReflectionTestUtils.setField(account, "balance", new BigDecimal("1000.00"));
        ReflectionTestUtils.setField(account, "id", 1L);
        Category category = new Category("testName", CategoryType.EXPENSE);
        ReflectionTestUtils.setField(category, "id", 10L);


        WithdrawalRequest request = new WithdrawalRequest(account.getId(), new BigDecimal("100.00"), category.getId(), "description");


        when(accountRepository.findByIdAndUserId(request.accountId(), ownerId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(request.categoryId())).thenReturn(Optional.of(category));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));


        TransactionResponse response = transactionService.withdraw(ownerId, request);


        assertThat(account.getBalance()).isEqualByComparingTo("900.00");
        assertThat(response.fromAccountId()).isEqualTo(account.getId());
        assertThat(response.toAccountId()).isNull();
        assertThat(response.categoryId()).isEqualTo(category.getId());
        assertThat(response.amount()).isEqualByComparingTo(request.amount());
        assertThat(response.type()).isEqualTo(TransactionType.WITHDRAWAL);

    }


    @Test
    void withdraw_shouldThrowBusinessRuleException_whenInsufficientFunds() {

        Long ownerId = 5L;
        User user = new User("test@finledger.com", "hash", UserRole.USER, "Test User");
        Account account = new Account(user, "FL-1234567890ABCDEF", "EUR");
        ReflectionTestUtils.setField(account, "balance", new BigDecimal("1000.00"));
        ReflectionTestUtils.setField(account, "id", 1L);

        WithdrawalRequest request = new WithdrawalRequest(account.getId(), new BigDecimal("1010.00"), null, "description");
        when(accountRepository.findByIdAndUserId(request.accountId(), ownerId)).thenReturn(Optional.of(account));


        assertThatThrownBy(() -> transactionService.withdraw(ownerId, request)).isInstanceOf(BusinessRuleException.class).hasMessageContaining("Insufficient funds");
        verify(transactionRepository, never()).save(any());

    }


    @Test
    void findById_shouldThrowResourceNotFoundException_whenTransactionNotOwnedByUser() {
        Long ownerId = 5L;

        when(transactionRepository.findByIdAndUserId(1L, ownerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.findById(1L, ownerId)).isInstanceOf(ResourceNotFoundException.class);


    }

    @Test
    @SuppressWarnings("unchecked")
    void findAll_shouldCapPageSizeToMax100_whenRequestedSizeExceedsLimit() {

        Long ownerId = 5L;
        Pageable requestedPageable = PageRequest.of(0, 500);


        when(transactionRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());

        transactionService.findAll(ownerId, null, requestedPageable);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(transactionRepository).findAll(any(Specification.class), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();

        assertThat(captured.getPageSize()).isEqualTo(100);
        assertThat(captured.getPageNumber()).isEqualTo(0);
        assertThat(captured.getSort().isSorted()).isTrue();


    }


}

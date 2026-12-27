package com.finledger.transaction;


import com.finledger.account.Account;
import com.finledger.account.AccountRepository;
import com.finledger.category.Category;
import com.finledger.category.CategoryRepository;
import com.finledger.category.CategoryType;
import com.finledger.exception.BusinessRuleException;
import com.finledger.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TransactionService {

    private static final int MAX_PAGE_SIZE = 100;


    private final TransactionRepository transactionRepository;

    private final CategoryRepository categoryRepository;

    private final AccountRepository accountRepository;


    public TransactionService(TransactionRepository transactionRepository, CategoryRepository categoryRepository, AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.accountRepository = accountRepository;
    }


    private Category resolveCategory(Long categoryId, CategoryType type) {

        if (categoryId == null) {
            return null;
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        if (category.getType() != type) {
            throw new BusinessRuleException("Wrong category type.");
        }
        return category;

    }

    private Pageable sanitizePageable(Pageable pageable) {
        int pageNumber = Math.max(0, pageable.getPageNumber());
        int pageSize = Math.min(Math.max(1, pageable.getPageSize()), MAX_PAGE_SIZE);
        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        return PageRequest.of(pageNumber, pageSize, sort);
    }


    @Transactional
    public TransactionResponse deposit(Long ownerId, DepositRequest request) {

        Account account = accountRepository.findByIdAndUserId(request.accountId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));

        Category category = resolveCategory(request.categoryId(), CategoryType.INCOME);

        account.deposit(request.amount());

        Transaction transaction = new Transaction(
                account.getUser(), UUID.randomUUID().toString(), null, account, category, request.amount(), TransactionType.DEPOSIT, request.description()
        );

        Transaction saved = transactionRepository.save(transaction);

        return TransactionResponse.from(saved);

    }

    @Transactional
    public TransactionResponse withdraw(Long ownerId, WithdrawalRequest request) {

        Account account = accountRepository.findByIdAndUserId(request.accountId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));

        Category category = resolveCategory(request.categoryId(), CategoryType.EXPENSE);

        account.withdraw(request.amount());

        Transaction transaction = new Transaction(
                account.getUser(), UUID.randomUUID().toString(), account, null, category, request.amount(), TransactionType.WITHDRAWAL, request.description()
        );

        Transaction saved = transactionRepository.save(transaction);

        return TransactionResponse.from(saved);


    }


    public TransactionResponse findById(Long id, Long ownerId) {

        Transaction transaction = transactionRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));


        return TransactionResponse.from(transaction);
    }


    public PageResponse<TransactionResponse> findAll(Long ownerId, TransactionFilter filter, Pageable pageable) {

        Specification<Transaction> spec = TransactionSpecifications.hasOwnerId(ownerId);

        if (filter != null) {

            if (filter.accountId() != null) {
                spec = spec.and(TransactionSpecifications.hasAccountId(filter.accountId()));
            }
            if (filter.type() != null) {
                spec = spec.and(TransactionSpecifications.hasType(filter.type()));
            }
            if (filter.categoryId() != null) {
                spec = spec.and(TransactionSpecifications.hasCategoryId(filter.categoryId()));
            }
            if (filter.fromDate() != null) {
                spec = spec.and(TransactionSpecifications.createdFrom(filter.fromDate()));
            }
            if (filter.toDate() != null) {
                spec = spec.and(TransactionSpecifications.createdTo(filter.toDate()));
            }
            if (filter.minAmount() != null) {
                spec = spec.and(TransactionSpecifications.minAmount(filter.minAmount()));
            }
            if (filter.maxAmount() != null) {
                spec = spec.and(TransactionSpecifications.maxAmount(filter.maxAmount()));
            }
        }

        Pageable safePageable = sanitizePageable(pageable);

        Page<TransactionResponse> page = transactionRepository.findAll(spec, safePageable).map(transaction -> TransactionResponse.from(transaction));


        return PageResponse.from(page);
    }


}

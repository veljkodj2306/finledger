package com.finledger.account;

import com.finledger.exception.BusinessRuleException;
import com.finledger.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;


    @Column(name = "account_number", nullable = false, unique = true, length = 34)
    private String accountNumber;


    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;


    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;


    protected Account() {
    }


    public Account(User user, String accountNumber, String currency) {
        this.user = user;
        this.accountNumber = accountNumber;
        this.currency = currency;

    }


    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }


    public void close() {

        if (this.status == AccountStatus.CLOSED) {
            throw new BusinessRuleException("Account is already closed");
        }
        if (this.balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessRuleException("Account cannot be closed because balance is greater than 0");
        }

        this.status = AccountStatus.CLOSED;
    }


    public void deposit(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Amount must be greater than 0.");
        }


        if (this.status != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("This account is not active.");
        }

        this.balance = this.balance.add(amount);
    }


    public void withdraw(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Amount must be greater than 0.");
        }


        if (this.status != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("This account is not active.");
        }

        if (this.balance.compareTo(amount) < 0) {
            throw new BusinessRuleException("Insufficient funds");
        }

        this.balance = this.balance.subtract(amount);


    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

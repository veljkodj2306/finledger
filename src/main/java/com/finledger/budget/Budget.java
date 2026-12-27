package com.finledger.budget;


import com.finledger.category.Category;
import com.finledger.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "budgets")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 3)
    private String currency;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;


    @Column(name = "monthly_limit", precision = 19, scale = 4, nullable = false)
    private BigDecimal monthlyLimit;


    @Column(name = "month_year", nullable = false, length = 7)
    private String monthYear;


    protected Budget() {
    }

    public Budget(User user, String currency, Category category, BigDecimal monthlyLimit, String monthYear) {
        this.user = user;
        this.currency = currency;
        this.category = category;
        this.monthlyLimit = monthlyLimit;
        this.monthYear = monthYear;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getCurrency() {
        return currency;
    }

    public Category getCategory() {
        return category;
    }

    public BigDecimal getMonthlyLimit() {
        return monthlyLimit;
    }

    public String getMonthYear() {
        return monthYear;
    }
}

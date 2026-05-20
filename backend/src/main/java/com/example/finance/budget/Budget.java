package com.example.finance.budget;

import com.example.finance.category.Category;
import com.example.finance.user.AppUser;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.YearMonth;

@Entity
@Table(name = "budgets", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "category_id", "month"}))
public class Budget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private AppUser user;

    @ManyToOne(optional = false)
    private Category category;

    @Column(nullable = false)
    private String month;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal limitAmount;

    protected Budget() {
    }

    public Budget(AppUser user, Category category, YearMonth month, BigDecimal limitAmount) {
        this.user = user;
        this.category = category;
        this.month = month.toString();
        this.limitAmount = limitAmount;
    }

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public YearMonth getMonth() {
        return YearMonth.parse(month);
    }

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public void update(Category category, YearMonth month, BigDecimal limitAmount) {
        this.category = category;
        this.month = month.toString();
        this.limitAmount = limitAmount;
    }
}

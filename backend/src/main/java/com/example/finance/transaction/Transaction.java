package com.example.finance.transaction;

import com.example.finance.category.Category;
import com.example.finance.user.AppUser;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;

@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private AppUser user;

    @ManyToOne(optional = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String merchant;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private String tag;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Transaction() {
    }

    public Transaction(AppUser user, Category category, TransactionType type, BigDecimal amount, LocalDate date,
                       String merchant, String description, String tag) {
        this.user = user;
        this.category = category;
        this.type = type;
        this.amount = amount;
        this.date = date;
        this.merchant = merchant;
        this.description = description;
        this.tag = tag;
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public Category getCategory() {
        return category;
    }

    public TransactionType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getMerchant() {
        return merchant;
    }

    public String getDescription() {
        return description;
    }

    public String getTag() {
        return tag;
    }

    public void update(Category category, TransactionType type, BigDecimal amount, LocalDate date,
                       String merchant, String description, String tag) {
        this.category = category;
        this.type = type;
        this.amount = amount;
        this.date = date;
        this.merchant = merchant;
        this.description = description;
        this.tag = tag;
    }
}

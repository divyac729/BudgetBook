package com.example.finance.analytics;

import com.example.finance.budget.BudgetRepository;
import com.example.finance.config.CurrentUser;
import com.example.finance.transaction.Transaction;
import com.example.finance.transaction.TransactionRepository;
import com.example.finance.transaction.TransactionType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final CurrentUser currentUser;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;

    public AnalyticsController(CurrentUser currentUser, TransactionRepository transactionRepository,
                               BudgetRepository budgetRepository) {
        this.currentUser = currentUser;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@RequestParam String month, Authentication authentication) {
        var user = currentUser.get(authentication);
        YearMonth yearMonth = YearMonth.parse(month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();
        List<Transaction> transactions = transactionRepository.findAllByUserAndDateBetweenOrderByDateDesc(user, start, end);

        BigDecimal income = sum(transactions, TransactionType.INCOME);
        BigDecimal expenses = sum(transactions, TransactionType.EXPENSE);

        var categorySpend = transactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(t -> t.getCategory().getName(),
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)))
                .entrySet()
                .stream()
                .map(entry -> new CategorySpend(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(CategorySpend::amount).reversed())
                .toList();

        var budgets = budgetRepository.findAllByUserAndMonthOrderByCategory_Name(user, month).stream()
                .map(budget -> {
                    BigDecimal spent = categorySpend.stream()
                            .filter(item -> item.category().equals(budget.getCategory().getName()))
                            .map(CategorySpend::amount)
                            .findFirst()
                            .orElse(BigDecimal.ZERO);
                    BigDecimal percent = budget.getLimitAmount().compareTo(BigDecimal.ZERO) == 0
                            ? BigDecimal.ZERO
                            : spent.multiply(BigDecimal.valueOf(100)).divide(budget.getLimitAmount(), 2, RoundingMode.HALF_UP);
                    return new BudgetProgress(budget.getCategory().getName(), budget.getLimitAmount(), spent, percent);
                })
                .toList();

        var tagSummary = transactions.stream()
                .collect(Collectors.groupingBy(Transaction::getTag,
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)))
                .entrySet()
                .stream()
                .map(entry -> new TagSummary(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(TagSummary::amount).reversed())
                .toList();

        var dailyCashflow = transactions.stream()
                .collect(Collectors.groupingBy(Transaction::getDate))
                .entrySet()
                .stream()
                .map(entry -> {
                    BigDecimal dayIncome = sum(entry.getValue(), TransactionType.INCOME);
                    BigDecimal dayExpenses = sum(entry.getValue(), TransactionType.EXPENSE);
                    return new DailyCashflow(entry.getKey(), dayIncome, dayExpenses);
                })
                .sorted(Comparator.comparing(DailyCashflow::date))
                .toList();

        return new DashboardResponse(income, expenses, income.subtract(expenses), categorySpend, budgets, tagSummary,
                dailyCashflow, transactions.stream().limit(8).map(RecentTransaction::from).toList());
    }

    private BigDecimal sum(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record DashboardResponse(BigDecimal income, BigDecimal expenses, BigDecimal net,
                                    List<CategorySpend> categorySpend, List<BudgetProgress> budgets,
                                    List<TagSummary> tagSummary, List<DailyCashflow> dailyCashflow,
                                    List<RecentTransaction> recentTransactions) {
    }

    public record CategorySpend(String category, BigDecimal amount) {
    }

    public record BudgetProgress(String category, BigDecimal limitAmount, BigDecimal spent, BigDecimal percentUsed) {
    }

    public record TagSummary(String tag, BigDecimal amount) {
    }

    public record DailyCashflow(LocalDate date, BigDecimal income, BigDecimal expenses) {
    }

    public record RecentTransaction(Long id, String type, BigDecimal amount, LocalDate date, String merchant,
                                    String category, String tag) {
        static RecentTransaction from(Transaction transaction) {
            return new RecentTransaction(transaction.getId(), transaction.getType().name(), transaction.getAmount(),
                    transaction.getDate(), transaction.getMerchant(), transaction.getCategory().getName(),
                    transaction.getTag());
        }
    }
}

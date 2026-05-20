package com.example.finance.budget;

import com.example.finance.category.CategoryService;
import com.example.finance.config.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {
    private final CurrentUser currentUser;
    private final BudgetRepository budgetRepository;
    private final CategoryService categoryService;

    public BudgetController(CurrentUser currentUser, BudgetRepository budgetRepository, CategoryService categoryService) {
        this.currentUser = currentUser;
        this.budgetRepository = budgetRepository;
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<BudgetResponse> list(@RequestParam String month, Authentication authentication) {
        return budgetRepository.findAllByUserAndMonthOrderByCategory_Name(currentUser.get(authentication), month).stream()
                .map(BudgetResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse create(@Valid @RequestBody BudgetRequest request, Authentication authentication) {
        var user = currentUser.get(authentication);
        var budget = new Budget(user, categoryService.getOrCreate(user, request.category()),
                YearMonth.parse(request.month()), request.limitAmount());
        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @PutMapping("/{id}")
    public BudgetResponse update(@PathVariable Long id, @Valid @RequestBody BudgetRequest request,
                                 Authentication authentication) {
        var user = currentUser.get(authentication);
        var budget = budgetRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Budget not found"));
        budget.update(categoryService.getOrCreate(user, request.category()), YearMonth.parse(request.month()),
                request.limitAmount());
        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        var user = currentUser.get(authentication);
        var budget = budgetRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Budget not found"));
        budgetRepository.delete(budget);
    }

    public record BudgetRequest(@NotBlank String category, @NotBlank String month,
                                @NotNull @DecimalMin("0.01") BigDecimal limitAmount) {
    }

    public record BudgetResponse(Long id, String category, String categoryColor, String month, BigDecimal limitAmount) {
        static BudgetResponse from(Budget budget) {
            return new BudgetResponse(budget.getId(), budget.getCategory().getName(), budget.getCategory().getColor(),
                    budget.getMonth().toString(), budget.getLimitAmount());
        }
    }
}

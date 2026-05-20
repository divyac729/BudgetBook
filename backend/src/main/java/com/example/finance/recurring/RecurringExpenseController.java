package com.example.finance.recurring;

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
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/recurring-expenses")
public class RecurringExpenseController {
    private final CurrentUser currentUser;
    private final RecurringExpenseRepository recurringExpenseRepository;
    private final CategoryService categoryService;

    public RecurringExpenseController(CurrentUser currentUser, RecurringExpenseRepository recurringExpenseRepository,
                                      CategoryService categoryService) {
        this.currentUser = currentUser;
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<RecurringExpenseResponse> list(Authentication authentication) {
        return recurringExpenseRepository.findAllByUserOrderByNextDueDate(currentUser.get(authentication)).stream()
                .map(RecurringExpenseResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecurringExpenseResponse create(@Valid @RequestBody RecurringExpenseRequest request,
                                           Authentication authentication) {
        var user = currentUser.get(authentication);
        var expense = new RecurringExpense(user, categoryService.getOrCreate(user, request.category()), request.name(),
                request.amount(), request.frequency(), request.nextDueDate());
        return RecurringExpenseResponse.from(recurringExpenseRepository.save(expense));
    }

    @PutMapping("/{id}")
    public RecurringExpenseResponse update(@PathVariable Long id, @Valid @RequestBody RecurringExpenseRequest request,
                                           Authentication authentication) {
        var user = currentUser.get(authentication);
        var expense = recurringExpenseRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurring expense not found"));
        expense.update(categoryService.getOrCreate(user, request.category()), request.name(), request.amount(),
                request.frequency(), request.nextDueDate(), request.active());
        return RecurringExpenseResponse.from(recurringExpenseRepository.save(expense));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        var user = currentUser.get(authentication);
        var expense = recurringExpenseRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurring expense not found"));
        recurringExpenseRepository.delete(expense);
    }

    public record RecurringExpenseRequest(@NotBlank String name,
                                          @NotNull @DecimalMin("0.01") BigDecimal amount,
                                          @NotBlank String category,
                                          @NotNull Frequency frequency,
                                          @NotNull LocalDate nextDueDate,
                                          boolean active) {
    }

    public record RecurringExpenseResponse(Long id, String name, BigDecimal amount, String category,
                                           String categoryColor, Frequency frequency, LocalDate nextDueDate,
                                           boolean active) {
        static RecurringExpenseResponse from(RecurringExpense expense) {
            return new RecurringExpenseResponse(expense.getId(), expense.getName(), expense.getAmount(),
                    expense.getCategory().getName(), expense.getCategory().getColor(), expense.getFrequency(),
                    expense.getNextDueDate(), expense.isActive());
        }
    }
}

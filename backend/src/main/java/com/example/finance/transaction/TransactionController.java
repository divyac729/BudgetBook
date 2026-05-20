package com.example.finance.transaction;

import com.example.finance.category.CategoryService;
import com.example.finance.config.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final CurrentUser currentUser;
    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;

    public TransactionController(CurrentUser currentUser, TransactionRepository transactionRepository,
                                 CategoryService categoryService) {
        this.currentUser = currentUser;
        this.transactionRepository = transactionRepository;
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<TransactionResponse> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
                                          Authentication authentication) {
        var user = currentUser.get(authentication);
        var transactions = start != null && end != null
                ? transactionRepository.findAllByUserAndDateBetweenOrderByDateDesc(user, start, end)
                : transactionRepository.findAllByUserOrderByDateDesc(user);
        return transactions.stream().map(TransactionResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@Valid @RequestBody TransactionRequest request, Authentication authentication) {
        var user = currentUser.get(authentication);
        var category = categoryService.getOrCreate(user, request.category());
        var transaction = new Transaction(user, category, request.type(), request.amount(), request.date(),
                request.merchant(), request.description(), request.tag());
        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@PathVariable Long id, @Valid @RequestBody TransactionRequest request,
                                      Authentication authentication) {
        var user = currentUser.get(authentication);
        var transaction = transactionRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        transaction.update(categoryService.getOrCreate(user, request.category()), request.type(), request.amount(),
                request.date(), request.merchant(), request.description(), request.tag());
        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        var user = currentUser.get(authentication);
        var transaction = transactionRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        transactionRepository.delete(transaction);
    }

    public record TransactionRequest(@NotNull TransactionType type,
                                     @NotNull @DecimalMin("0.01") BigDecimal amount,
                                     @NotNull LocalDate date,
                                     @NotBlank String merchant,
                                     @NotBlank String description,
                                     @NotBlank String category,
                                     @NotBlank String tag) {
    }

    public record TransactionResponse(Long id, TransactionType type, BigDecimal amount, LocalDate date, String merchant,
                                      String description, String category, String categoryColor, String tag) {
        static TransactionResponse from(Transaction transaction) {
            return new TransactionResponse(transaction.getId(), transaction.getType(), transaction.getAmount(),
                    transaction.getDate(), transaction.getMerchant(), transaction.getDescription(),
                    transaction.getCategory().getName(), transaction.getCategory().getColor(), transaction.getTag());
        }
    }
}

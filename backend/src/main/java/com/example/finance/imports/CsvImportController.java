package com.example.finance.imports;

import com.example.finance.category.CategoryService;
import com.example.finance.config.CurrentUser;
import com.example.finance.transaction.Transaction;
import com.example.finance.transaction.TransactionRepository;
import com.example.finance.transaction.TransactionType;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/imports")
public class CsvImportController {
    private final CurrentUser currentUser;
    private final CategoryService categoryService;
    private final TransactionRepository transactionRepository;

    public CsvImportController(CurrentUser currentUser, CategoryService categoryService,
                               TransactionRepository transactionRepository) {
        this.currentUser = currentUser;
        this.categoryService = categoryService;
        this.transactionRepository = transactionRepository;
    }

    @PostMapping("/transactions")
    public ImportResponse importTransactions(@RequestParam("file") MultipartFile file, Authentication authentication) {
        var user = currentUser.get(authentication);
        int count = 0;
        try (var reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            Iterable<CSVRecord> records = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setTrim(true)
                    .build()
                    .parse(reader);

            for (CSVRecord record : records) {
                String amountText = record.get("amount");
                BigDecimal amount = new BigDecimal(amountText.replace("$", "").replace(",", ""));
                TransactionType type = amount.signum() < 0 ? TransactionType.EXPENSE : TransactionType.INCOME;
                BigDecimal absoluteAmount = amount.abs();
                String categoryName = valueOrDefault(record, "category", guessCategory(record.get("merchant")));
                String tag = valueOrDefault(record, "tag", type == TransactionType.EXPENSE ? "card" : "deposit");
                var category = categoryService.getOrCreate(user, categoryName);
                transactionRepository.save(new Transaction(user, category, type, absoluteAmount,
                        LocalDate.parse(record.get("date")), record.get("merchant"),
                        valueOrDefault(record, "description", record.get("merchant")), tag));
                count++;
            }
            return new ImportResponse(count);
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "CSV must include date, merchant, amount, and optional description, category, tag columns");
        }
    }

    private String valueOrDefault(CSVRecord record, String key, String fallback) {
        return record.isMapped(key) && record.get(key) != null && !record.get(key).isBlank() ? record.get(key) : fallback;
    }

    private String guessCategory(String merchant) {
        String value = merchant.toLowerCase();
        if (value.contains("payroll") || value.contains("salary")) return "Income";
        if (value.contains("whole") || value.contains("market") || value.contains("grocery")) return "Groceries";
        if (value.contains("uber") || value.contains("lyft") || value.contains("gas")) return "Transport";
        if (value.contains("netflix") || value.contains("spotify")) return "Subscriptions";
        return "Uncategorized";
    }

    public record ImportResponse(int imported) {
    }
}

package com.example.finance.report;

import com.example.finance.analytics.AnalyticsController;
import com.example.finance.config.CurrentUser;
import com.example.finance.transaction.TransactionRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final CurrentUser currentUser;
    private final TransactionRepository transactionRepository;
    private final AnalyticsController analyticsController;

    public ReportController(CurrentUser currentUser, TransactionRepository transactionRepository,
                            AnalyticsController analyticsController) {
        this.currentUser = currentUser;
        this.transactionRepository = transactionRepository;
        this.analyticsController = analyticsController;
    }

    @GetMapping("/monthly.pdf")
    public ResponseEntity<byte[]> monthlyPdf(@RequestParam String month, Authentication authentication) {
        var user = currentUser.get(authentication);
        YearMonth yearMonth = YearMonth.parse(month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();
        var transactions = transactionRepository.findAllByUserAndDateBetweenOrderByDateDesc(user, start, end);
        var dashboard = analyticsController.dashboard(month, authentication);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            Document document = new Document();
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("Personal Finance Monthly Report"));
            document.add(new Paragraph("Month: " + month));
            document.add(new Paragraph("Income: $" + dashboard.income()));
            document.add(new Paragraph("Expenses: $" + dashboard.expenses()));
            document.add(new Paragraph("Net: $" + dashboard.net()));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Category spending"));
            for (var item : dashboard.categorySpend()) {
                document.add(new Paragraph(item.category() + ": $" + item.amount()));
            }
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Recent transactions"));
            for (var transaction : transactions.stream().limit(20).toList()) {
                document.add(new Paragraph(transaction.getDate() + " | " + transaction.getMerchant() + " | "
                        + transaction.getCategory().getName() + " | $" + transaction.getAmount()));
            }
            document.close();
        } catch (DocumentException exception) {
            throw new IllegalStateException("Could not generate PDF report", exception);
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=finance-report-" + month + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(output.toByteArray());
    }
}

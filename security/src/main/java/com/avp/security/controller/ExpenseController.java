package com.avp.security.controller;

import com.avp.security.auth.CreateIncomeRequest;
import com.avp.security.dto.ExpenseSummaryDto;
import com.avp.security.dto.IncomeSummaryDto;
import com.avp.security.dto.YearlyExpenseSummary;
import com.avp.security.dto.YearlyIncomeSummaryDto;
import com.avp.security.model.Expense;
import com.avp.security.model.Income;
import com.avp.security.repository.ExpenseRepository;
import com.avp.security.service.ExpenseService;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;

    @PostMapping("/monthly")
    public ResponseEntity<?> createOrUpdateIncome(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateIncomeRequest request
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        expenseService.upsertMonthlyExpense(
                user.getId(),
                request.year(),
                request.month(),
                request.amount()
        );
        return ResponseEntity.ok().build();
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadExpenses(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam("file")MultipartFile file
            )
    {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        expenseService.importFromCsv(user.getId(), file);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public List<Expense> getExpense(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam Integer year
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();

        return expenseRepository.findByUserAndYear(user, year);
    }

    @GetMapping("/summary/yearly")
    public List<YearlyExpenseSummary> getYearlyExpenseSummary(
            @AuthenticationPrincipal UserDetails principal
    ) {
        User user  = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();
        return expenseRepository.findYearlyExpenseSummary(user);
    }

    @GetMapping("/summary")
    public List<ExpenseSummaryDto> getExpenseSummary(
            @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();

        return expenseRepository.findMonthlyExpenseSummary(user);
    }
}

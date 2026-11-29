package com.avp.security.controller;

import com.avp.security.auth.CreateIncomeRequest;
import com.avp.security.dto.IncomeSummaryDto;
import com.avp.security.dto.YearlyIncomeSummaryDto;
import com.avp.security.model.Income;
import com.avp.security.repository.IncomeRepository;
import com.avp.security.service.IncomeService;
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
@RequestMapping("/api/incomes")
@RequiredArgsConstructor
public class IncomeController {

    private final IncomeService incomeService;
    private final UserRepository userRepository;
    private final IncomeRepository incomeRepository;

    @PostMapping("/monthly")
    public ResponseEntity<?> createOrUpdateIncome(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateIncomeRequest request
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        incomeService.upsertMonthlyIncome(
                user.getId(),
                request.year(),
                request.month(),
                request .amount()
        );
        return ResponseEntity.ok().build();
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadIncome(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam("file") MultipartFile file
    )
    {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        incomeService.importFromCsv(user.getId(), file);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public List<Income> getIncomes(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam Integer year
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();

        return incomeRepository.findByUserAndYear(user, year);
    }

    @GetMapping("/summary")
    public List<IncomeSummaryDto> getIncomeSummary(
            @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();

        return incomeRepository.findMonthlyIncomeSummary(user);
    }

    @GetMapping("/summary/yearly")
    public List<YearlyIncomeSummaryDto> getYearlyIncomeSummary(
            @AuthenticationPrincipal UserDetails principal
    ) {
        User user  = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();
        return incomeRepository.findYearlyIncomeSummary(user);
    }
}
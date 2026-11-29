package com.avp.security.service;

import com.avp.security.model.Expense;
import com.avp.security.repository.ExpenseRepository;
import com.avp.security.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;

    @Transactional
    public Expense upsertMonthlyExpense(
            Integer userId,
            Integer year,
            Integer month,
            BigDecimal amount
    ){
        return expenseRepository
                .findByUser_IdAndYearAndMonth(userId, year, month)
                .map(existing -> {
                    existing.setAmount(amount);
                    return expenseRepository.save(existing);
                })
                .orElseGet(() -> {
                    Expense expense = new Expense();
                    expense.setUser(userRepository.getReferenceById(userId));
                    expense.setYear(year);
                    expense.setMonth(month);
                    expense.setAmount(amount);
                    return expenseRepository.save(expense);
                });
    }

    @Transactional
    public void importFromCsv(Integer userId, MultipartFile file) {
        try (
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)
            )
            ){
               reader.lines()
                       .skip(1)
                          .forEach(line -> {
                              if(line.isBlank()) return;
                              String[] cols = line.split(",");
                              if(cols.length < 3) return;
                              Integer year = Integer.valueOf(cols[0].trim());
                              Integer month = Integer.valueOf(cols[1].trim());
                              BigDecimal amount = new BigDecimal(cols[2].trim());
                              upsertMonthlyExpense(userId,year,month,amount);
                            });
            } catch (IOException e) {
            throw new RuntimeException("CSV import failed", e);
        }
    }
}

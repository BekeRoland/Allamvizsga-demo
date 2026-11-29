package com.avp.security.service;

import com.avp.security.model.Income;
import com.avp.security.repository.IncomeRepository;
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

@Service
@RequiredArgsConstructor
public class IncomeService {

    private final IncomeRepository incomeRepository;
    private final UserRepository userRepository;

    @Transactional
    public Income upsertMonthlyIncome(
            Integer userId,
            Integer year,
            Integer month,
            BigDecimal amount
    ){
        return incomeRepository
                .findByUser_IdAndYearAndMonth(userId, year,month)
                .map(existing -> {
                    existing.setAmount(amount);
                    return existing;
                })
                .orElseGet(() -> {
                    Income income = new Income();
                    income.setUser(userRepository.getReferenceById(userId));
                    income.setYear(year);
                    income.setMonth(month);
                    income.setAmount(amount);
                    return incomeRepository.save(income);
                });
    }

    @Transactional
    public void importFromCsv(Integer userId, MultipartFile file) {
        try (
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(file.getInputStream(),  StandardCharsets.UTF_8)
                )
        ){
            reader.lines()
                    .skip(1)
                    .forEach(line -> {
                        if(line.isBlank()) return;
                        String[] cols = line.split(",");
                        if(cols.length < 3) return;
                        Integer year = Integer.valueOf(cols[0]);
                        Integer month = Integer.valueOf(cols[1]);
                        BigDecimal amount = new BigDecimal(cols[2]);
                        upsertMonthlyIncome(userId,year,month,amount);
                    });
        } catch (IOException e) {
            throw new RuntimeException("Csv import failed",e);
        }
    }
}

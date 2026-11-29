package com.avp.security.service;

import com.avp.security.model.Expense;
import com.avp.security.repository.ExpenseRepository;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseExportService {
    private final ExpenseRepository expenseRepository;

    public byte[] exportExpenseCsv(User user, Integer year){
        List<Expense> expenses = expenseRepository.findByUserAndYear(user ,year);

        StringBuilder sb = new StringBuilder();
        sb.append("year,month,amount\n");
        for (Expense expense : expenses) {
            sb.append(expense.getYear())
                    .append(",")
                    .append(expense.getMonth())
                    .append(",")
                    .append(expense.getAmount())
                    .append("\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }
}

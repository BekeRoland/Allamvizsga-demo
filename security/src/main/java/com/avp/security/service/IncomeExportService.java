package com.avp.security.service;

import com.avp.security.model.Income;
import com.avp.security.repository.IncomeRepository;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class IncomeExportService {

    private final IncomeRepository incomeRepository;

    public byte[] exportIncomeCsv(User user, Integer year){
        List<Income> incomes = incomeRepository.findByUserAndYear(user ,year);

        StringBuilder sb = new StringBuilder();
        sb.append("year,month,amount\n");
        for (Income income : incomes) {
            sb.append(income.getYear())
                    .append(",")
                    .append(income.getMonth())
                    .append(",")
                    .append(income.getAmount())
                    .append("\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }
}

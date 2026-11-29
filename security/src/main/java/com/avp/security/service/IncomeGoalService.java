package com.avp.security.service;

import com.avp.security.dto.IncomeGoalDto;
import com.avp.security.model.IncomeGoal;
import com.avp.security.repository.IncomeGoalRepository;
import com.avp.security.user.User;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class IncomeGoalService {

    private final IncomeGoalRepository incomeGoalRepository;


    @Transactional
    public IncomeGoal setYearlyGoal(
            User user,
            Integer year,
            BigDecimal targetAmount
    ) {
        return incomeGoalRepository
                .findByUserAndYear(user, year)
                .map(existing -> {
                    existing.setTargetAmount(targetAmount);
                    return existing;
                })
                .orElseGet(() -> {
                    IncomeGoal goal = new IncomeGoal();
                    goal.setUser(user);
                    goal.setYear(year);
                    goal.setTargetAmount(targetAmount);
                    return incomeGoalRepository.save(goal);
                });
    }


    @Transactional(readOnly = true)
    public IncomeGoalDto getGoal(User user, Integer year) {
        IncomeGoal goal = incomeGoalRepository
                .findByUserAndYear(user, year)
                .orElseThrow(() ->
                        new RuntimeException("Nincs beállított cél erre az évre")
                );

        return new IncomeGoalDto(
                goal.getYear(),
                goal.getTargetAmount()
        );
    }
}


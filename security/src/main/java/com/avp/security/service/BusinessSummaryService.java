package com.avp.security.service;

import com.avp.security.dto.BusinessSummaryResponse;
import com.avp.security.dto.ExpenseSummaryDto;
import com.avp.security.dto.IncomeSummaryDto;
import com.avp.security.dto.MonthlyBusinessSummary;
import com.avp.security.dto.ProductInsight;
import com.avp.security.model.Product;
import com.avp.security.repository.ExpenseRepository;
import com.avp.security.repository.IncomeRepository;
import com.avp.security.repository.ProductRepository;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class BusinessSummaryService {

    private final IncomeRepository incomeRepo;
    private final ExpenseRepository expenseRepo;
    private final ProductRepository productRepo;

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final MathContext MC = new MathContext(6, RoundingMode.HALF_UP);

    public BusinessSummaryResponse getMonthlySummaries(User user) {

        List<IncomeSummaryDto> incomes = incomeRepo.findMonthlyIncomeSummary(user);
        List<ExpenseSummaryDto> expenses = expenseRepo.findMonthlyExpenseSummary(user);

        Map<YearMonth, BigDecimal> incomeMap = incomes.stream()
                .collect(Collectors.toMap(
                        i -> YearMonth.of(i.year(), i.month()),
                        IncomeSummaryDto::amount
                ));

        Map<YearMonth, BigDecimal> expenseMap = expenses.stream()
                .collect(Collectors.toMap(
                        e -> YearMonth.of(e.year(), e.month()),
                        ExpenseSummaryDto::amount
                ));

        List<YearMonth> periods = Stream.concat(
                incomeMap.keySet().stream(),
                expenseMap.keySet().stream()
        ).distinct().sorted().toList();

        List<ProductInsight> products = mapProducts(user);
        List<MonthlyBusinessSummary> result = new ArrayList<>();

        for (int i = 0; i < periods.size(); i++) {
            YearMonth ym = periods.get(i);

            BigDecimal income = incomeMap.getOrDefault(ym, BigDecimal.ZERO);
            BigDecimal expense = expenseMap.getOrDefault(ym, BigDecimal.ZERO);
            BigDecimal profit = income.subtract(expense);

            MonthlyBusinessSummary prev = i > 0 ? result.get(i - 1) : null;

            result.add(new MonthlyBusinessSummary(
                    ym.getYear(),
                    ym.getMonthValue(),
                    income,
                    expense,
                    profit,
                    profitMargin(income, profit),
                    prev == null ? BigDecimal.ZERO : pctChange(income, prev.totalIncome()),
                    prev == null ? BigDecimal.ZERO : pctChange(expense, prev.totalExpense()),
                    prev == null ? BigDecimal.ZERO : pctChange(profit, prev.profit())
            ));
        }

        return new BusinessSummaryResponse(result, products);
    }

    private List<ProductInsight> mapProducts(User user) {
        return productRepo.findByUserAndIsActiveTrue(user).stream()
                .map(p -> new ProductInsight(
                        p.getName(),
                        p.getCategory().getName(),
                        p.getAvgPrice(),
                        p.getAvgCost(),
                        productMargin(p),
                        p.getIsActive()
                )).toList();
    }

    private BigDecimal productMargin(Product p) {
        if (p.getAvgPrice().compareTo(BigDecimal.ZERO) == 0)
            return BigDecimal.ZERO;

        return p.getAvgPrice()
                .subtract(p.getAvgCost())
                .divide(p.getAvgPrice(), MC)
                .multiply(HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal profitMargin(BigDecimal income, BigDecimal profit) {
        if (income == null || income.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return profit
                .divide(income, MC)
                .multiply(HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal pctChange(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return current
                .subtract(previous)
                .divide(previous, MC)
                .multiply(HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public MonthlyBusinessSummary getMonthlySummary(User user, String period) {
        BusinessSummaryResponse response = getMonthlySummaries(user);

        return response.months().stream()
                .filter(m -> period.equals(
                        String.format("%d-%02d", m.year(), m.month())
                ))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("Nincs adat erre a hónapra: " + period)
                );
    }
}

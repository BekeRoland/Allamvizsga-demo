package com.avp.security.dto;

import java.math.BigDecimal;

public record           MonthlyBusinessSummary(
        int year,
        int month,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal profit,
        BigDecimal profitMargin,       // %
        BigDecimal incomeChangePct,    // %
        BigDecimal expenseChangePct,   // %
        BigDecimal profitChangePct     // %
) {}

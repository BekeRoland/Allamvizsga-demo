package com.avp.security.dto;

import java.math.BigDecimal;

public record YearlyExpenseSummary (
        Integer year,
        BigDecimal totalexpense
) { }
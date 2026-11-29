package com.avp.security.dto;

import java.math.BigDecimal;

public record IncomeGoalDto(
        Integer year,
        BigDecimal targetAmount
) {}


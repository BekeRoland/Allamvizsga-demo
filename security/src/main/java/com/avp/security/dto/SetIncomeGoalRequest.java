package com.avp.security.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SetIncomeGoalRequest(
        @NotNull Integer year,
        @NotNull @Min(1) BigDecimal targetAmount
) {}


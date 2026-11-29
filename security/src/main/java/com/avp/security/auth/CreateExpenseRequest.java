package com.avp.security.auth;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateExpenseRequest (
        @NotNull @Min(2000)
        Integer year,
        @NotNull @Min(1) @Max(12)
        Integer month,
        @NotNull @Positive BigDecimal amount
){}

package com.avp.security.dto;

import java.math.BigDecimal;

public record ExpenseSummaryDto(
        Integer year,
        Integer month,
        BigDecimal amount
){}

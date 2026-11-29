package com.avp.security.dto;

import java.math.BigDecimal;

public record IncomeSummaryDto (
        Integer year,
        Integer month,
        BigDecimal amount
){}

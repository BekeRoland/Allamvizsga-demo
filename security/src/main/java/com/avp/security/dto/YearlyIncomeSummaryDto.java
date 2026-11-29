package com.avp.security.dto;

import java.math.BigDecimal;

public record YearlyIncomeSummaryDto (
        Integer year,
        BigDecimal totalincome
) { }

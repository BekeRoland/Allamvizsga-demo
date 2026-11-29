package com.avp.security.dto;

import java.math.BigDecimal;

public record ProductInsight(
        String name,
        String category,
        BigDecimal avgPrice,
        BigDecimal avgCost,
        BigDecimal margin,
        boolean active
) {}

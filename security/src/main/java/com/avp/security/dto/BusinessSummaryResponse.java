package com.avp.security.dto;

import java.util.List;

public record BusinessSummaryResponse(
        List<MonthlyBusinessSummary> months,
        List<ProductInsight> products
) {}


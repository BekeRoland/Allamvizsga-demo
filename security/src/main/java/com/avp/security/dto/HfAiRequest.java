package com.avp.security.dto;

import java.util.List;

public record HfAiRequest(
        MonthlyBusinessSummary summary,
        List<ProductInsight> products,
        List<String> flags
) {}

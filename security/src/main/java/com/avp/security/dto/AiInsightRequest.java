package com.avp.security.dto;

import java.util.List;

public record AiInsightRequest(
        MonthlyBusinessSummary summary,
        List<String> flags
) {}

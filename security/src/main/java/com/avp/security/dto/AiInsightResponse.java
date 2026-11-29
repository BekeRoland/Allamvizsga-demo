package com.avp.security.dto;

import java.util.List;

public record AiInsightResponse(
        String riskLevel,
        String mainIssue,
        List<String> insights,
        List<Recommendation> recommendations,
        String trendInterval,
        String trendForecast

) {}



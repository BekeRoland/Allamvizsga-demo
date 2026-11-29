package com.avp.security.dto;

public record Recommendation(
        String action,
        String target,
        String priority,
        String expectedImpact
) {}

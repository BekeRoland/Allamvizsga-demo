package com.avp.security.mapper;

import com.avp.security.dto.AiInsightDto;
import com.avp.security.model.AiInsight;

public class AiInsightMapper {

    public static AiInsightDto toDto(AiInsight entity) {
        return AiInsightDto.builder()
                .period(entity.getPeriod())
                .status(entity.getStatus())
                .insightJson(entity.getInsightJson())
                .generatedAt(entity.getGeneratedAt())
                .build();
    }
}
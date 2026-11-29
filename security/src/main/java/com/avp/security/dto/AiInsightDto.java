package com.avp.security.dto;

import com.avp.security.model.AiInsightStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AiInsightDto {

    private String period;
    private AiInsightStatus status;
    private String insightJson;
    private LocalDateTime generatedAt;
}
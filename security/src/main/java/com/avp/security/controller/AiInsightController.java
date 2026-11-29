package com.avp.security.controller;

import com.avp.security.dto.AiInsightDto;
import com.avp.security.mapper.AiInsightMapper;
import com.avp.security.model.AiInsight;
import com.avp.security.service.AiInsightService;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/insights")
@RequiredArgsConstructor
public class AiInsightController {

    private final AiInsightService aiInsightService;


    @GetMapping
    public ResponseEntity<AiInsightDto> getInsight(
            @AuthenticationPrincipal User user,
            @RequestParam String period
    ) {
        AiInsight insight = aiInsightService.getInsight(user, period);

        if (insight == null) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(AiInsightMapper.toDto(insight));
    }


    @PostMapping("/refresh")
    public ResponseEntity<AiInsightDto> refreshInsight(
            @AuthenticationPrincipal User user,
            @RequestParam String period
    ) {
        AiInsight insight = aiInsightService.refreshInsight(user, period);

        return ResponseEntity.ok(
                AiInsightDto.builder()
                        .period(insight.getPeriod())
                        .status(insight.getStatus())
                        .insightJson(insight.getInsightJson())
                        .generatedAt(insight.getGeneratedAt())
                        .build()
        );
    }
}
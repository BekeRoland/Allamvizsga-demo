package com.avp.security.controller;

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.BusinessSummaryResponse;
import com.avp.security.dto.HfAiRequest;
import com.avp.security.dto.MonthlyBusinessSummary;
import com.avp.security.service.BusinessSummaryService;
import com.avp.security.service.AiService;
import com.avp.security.service.RuleService;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class HfAiController {

    private final BusinessSummaryService summaryService;
    private final AiService aiService;
    private final RuleService ruleService;

    @PostMapping("/insights/monthly")
    public AiInsightResponse analyzeMonth(
            @AuthenticationPrincipal User user,
            @RequestParam int year,
            @RequestParam int month
    ) {
        BusinessSummaryResponse response = summaryService.getMonthlySummaries(user);

        MonthlyBusinessSummary summary = response.months().stream()
                .filter(s -> s.year() == year && s.month() == month)
                .findFirst()
                .orElseThrow();

        return aiService.analyzeToJson(
                new HfAiRequest(summary, response.products(), ruleService.evaluate(summary))
        );
    }
}

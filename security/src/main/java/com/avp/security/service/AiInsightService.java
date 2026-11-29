package com.avp.security.service;

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.BusinessSummaryResponse;
import com.avp.security.dto.HfAiRequest;
import com.avp.security.dto.MonthlyBusinessSummary;
import com.avp.security.model.AiInsight;
import com.avp.security.model.AiInsightStatus;
import com.avp.security.repository.AiInsightRepository;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AiInsightService {

    private final AiInsightRepository aiInsightRepository;
    private final AiService aiService;
    private final ObjectMapperService objectMapperService;
    private final BusinessSummaryService businessSummaryService;
    @Transactional(readOnly = true)
    public AiInsight getInsight(User user, String period) {
        return aiInsightRepository.findByUserAndPeriod(user, period)
                .orElse(null);
    }


    @Transactional
    public AiInsight refreshInsight(User user, String period) {

        BusinessSummaryResponse response = businessSummaryService.getMonthlySummaries(user);

        MonthlyBusinessSummary summary = response.months().stream()
                .filter(m -> period.equals(
                        String.format("%d-%02d", m.year(), m.month())
                ))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("Nincs adat erre a hónapra: " + period)
                );

        HfAiRequest request = new HfAiRequest(
                summary,
                response.products(),
                List.of("AUTO_REFRESH") // vagy Collections.emptyList()
        );

        String summaryJson = objectMapperService.toJson(request);
        String inputHash = DigestUtils.sha256Hex(summaryJson);

        Optional<AiInsight> existingOpt =
                aiInsightRepository.findByUserAndPeriod(user, period);

        if (existingOpt.isPresent()) {
            AiInsight existing = existingOpt.get();
            if (inputHash.equals(existing.getInputHash())
                    && existing.getStatus() == AiInsightStatus.VALID) {
                return existing;
            }
        }

        AiInsightResponse aiResponse = aiService.analyzeToJson(request);
        String insightJson = objectMapperService.toJson(aiResponse);

        AiInsight insight = existingOpt.orElseGet(AiInsight::new);
        insight.setUser(user);
        insight.setPeriod(period);
        insight.setInputHash(inputHash);
        insight.setInsightJson(insightJson);
        insight.setStatus(AiInsightStatus.VALID);
        insight.setGeneratedAt(LocalDateTime.now());

        return saveInsight(insight);
    }
    @Transactional
    public void markOutdated(User user, String period) {
        aiInsightRepository.findByUserAndPeriod(user, period)
                .ifPresent(insight -> {
                    insight.setStatus(AiInsightStatus.OUTDATED);
                    aiInsightRepository.save(insight);
                });
    }

    @Transactional
    public AiInsight saveInsight(AiInsight insight) {
        return aiInsightRepository.save(insight);
    }
}
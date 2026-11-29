package com.avp.security.service;

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.HfAiRequest;

public interface AiService {
    AiInsightResponse analyzeToJson(HfAiRequest request);
}

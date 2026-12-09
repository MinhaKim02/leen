package com.leen.poc.dto;

import java.util.List;

// 서버가 React로 돌려주는 응답 전체.
// mode: 실제로 어떤 방식으로 분석했는지 ("rule" 또는 "llm")
public record AnalyzeResponse(
        String mode,
        List<ConditionItem> items,
        List<String> questions,
        String message,  // 담당자가 확인하는 한국어 번역
        String reply,    // 크리에이터에게 그대로 보낼 메일 (lang 말로)
        String lang      // en, ja: 붙여넣은 답장에 쓰인 말
) {}

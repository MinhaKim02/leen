package com.leen.poc.service;

import com.leen.poc.dto.ConditionItem;

import java.util.List;

// 분석기 공통 규칙. 규칙 기반이든 LLM이든 "원문 → 12개 조건" 이라는 같은 일을 한다.
public interface Analyzer {
    List<ConditionItem> analyze(String text);
}

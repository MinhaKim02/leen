package com.leen.poc.dto;

// 조건표 한 줄.
// status: "확정"(동의함) | "불가" | "제안됨" | "불명확" | "빠짐"(미언급)
// quote: 판단 근거가 된 원문 문장 (빠짐이면 빈 문자열)
public record ConditionItem(String field, String status, String quote) {}

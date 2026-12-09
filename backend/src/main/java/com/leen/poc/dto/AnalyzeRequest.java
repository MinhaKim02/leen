package com.leen.poc.dto;

// React가 보내는 요청 본문: { "text": "메일 원문..." }
public record AnalyzeRequest(String text) {}

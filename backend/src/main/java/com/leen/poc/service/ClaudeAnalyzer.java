package com.leen.poc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leen.poc.dto.ConditionItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * LLM 분석기 (선택). ANTHROPIC_API_KEY가 있고 LEEN_MODE=llm일 때만 쓰인다.
 * Claude Messages API를 HTTP로 직접 호출하고, 돌아온 JSON을 ConditionItem 목록으로 바꾼다.
 */
@Component
public class ClaudeAnalyzer implements Analyzer {

    private final String apiKey;
    private final String model;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public ClaudeAnalyzer(@Value("${leen.anthropic.api-key}") String apiKey,
                          @Value("${leen.anthropic.model}") String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean hasKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public List<ConditionItem> analyze(String text) {
        try {
            String prompt = """
                    너는 화장품 브랜드와 크리에이터의 협업 조건을 정리하는 도우미다.
                    아래 자료만 근거로 쓰고, 자료에 없는 내용은 추측하지 마라.
                    항목(이 순서, 이 이름 그대로): %s
                    각 항목마다 {"field","status","quote"}를 만든다.
                    - status: "확정"(크리에이터가 적었거나 동의함), "불가"(하지 않기로 함. 예: "not included", "재사용은 안 돼요". 빠짐이 아니다),
                      "제안됨"(브랜드만 제안했고 크리에이터가 아직 답하지 않음), "불명확"(언급은 있지만 검토 중이거나 날짜나 금액이 모호함), "빠짐"(언급 없음)
                    - 머리줄이 없으면 크리에이터가 보낸 답장이다. 여러 메일이면 나중에 한 말이 앞의 말을 덮는다
                    - quote: 판단 근거가 된 원문 문장을 글자 그대로 복사. 빠짐이면 "".
                    JSON 하나만 출력: {"items":[...]}
                    자료:
                    \"\"\"
                    %s
                    \"\"\"
                    """.formatted(String.join(", ", Fields.names()), text);

            String body = mapper.writeValueAsString(Map.of(
                    "model", model,
                    "max_tokens", 2000,
                    "messages", List.of(Map.of("role", "user", "content", prompt))));

            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/messages"))
                    .timeout(Duration.ofSeconds(60))
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Claude API 오류 " + response.statusCode() + ": " + response.body());
            }

            // 응답 구조: { "content": [ { "type": "text", "text": "{...JSON...}" } ] }
            String answer = mapper.readTree(response.body()).path("content").get(0).path("text").asText();
            String json = answer.substring(answer.indexOf('{'), answer.lastIndexOf('}') + 1);
            JsonNode items = mapper.readTree(json).path("items");

            List<ConditionItem> result = new ArrayList<>();
            for (JsonNode item : items) {
                result.add(new ConditionItem(
                        item.path("field").asText(),
                        item.path("status").asText(),
                        item.path("quote").asText("")));
            }
            return result;
        } catch (Exception e) {
            throw new RuntimeException("LLM 분석 실패: " + e.getMessage(), e);
        }
    }
}

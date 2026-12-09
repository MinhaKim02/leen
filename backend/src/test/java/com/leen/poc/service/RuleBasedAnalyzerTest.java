package com.leen.poc.service;

import com.leen.poc.dto.ConditionItem;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

// 예시 메일(src/test/resources/sample-mail.txt)을 넣으면 기대한 대로 분류되는지 확인한다.
class RuleBasedAnalyzerTest {

    @Test
    void 예시_메일을_12개_조건으로_분류한다() throws Exception {
        String text = new String(
                getClass().getResourceAsStream("/sample-mail.txt").readAllBytes(), StandardCharsets.UTF_8);

        List<ConditionItem> items = new RuleBasedAnalyzer().analyze(text);
        Map<String, String> status = items.stream()
                .collect(Collectors.toMap(ConditionItem::field, ConditionItem::status));

        assertEquals(12, items.size());
        // 브랜드만 말하고 크리에이터가 답하지 않은 조건은 합의가 아니라 제안
        assertEquals("제안됨", status.get("제품"));
        assertEquals("제안됨", status.get("콘텐츠 형식과 수량"));
        assertEquals("불명확", status.get("게시 일정"));
        assertEquals("불명확", status.get("보수"));
        assertEquals("불명확", status.get("2차 활용 권한"));
        assertEquals("빠짐", status.get("정산 방식과 시점"));
        assertEquals("빠짐", status.get("성과 공유"));
    }

    // 고객검증에서 나온 답장: 이미 적힌 조건은 다시 묻지 않고, 거절은 빠짐이 아니라 불가
    static final String REPLY = "I'm happy with the $800 flat fee for 1 YouTube video about your serum. I can post on January 15. "
            + "Please pay by bank transfer within 30 days after posting. I'll share views and clicks 7 days after posting. "
            + "Reusing the video in your ads is not included.";

    @Test
    void 답장에_적힌_조건은_정해지고_거절은_불가() {
        Map<String, String> status = new RuleBasedAnalyzer().analyze(REPLY).stream()
                .collect(Collectors.toMap(ConditionItem::field, ConditionItem::status));

        assertEquals("확정", status.get("보수"));
        assertEquals("확정", status.get("협업 방식"));
        assertEquals("확정", status.get("콘텐츠 형식과 수량"));
        assertEquals("확정", status.get("게시 일정"));
        assertEquals("확정", status.get("정산 방식과 시점"));
        assertEquals("확정", status.get("성과 공유"));
        assertEquals("불가", status.get("2차 활용 권한"));
        assertEquals("빠짐", status.get("샘플 발송"));
    }

    @Test
    void 다시_물어볼_메일은_정해지지_않은_것만_묻는다() {
        var items = new RuleBasedAnalyzer().analyze(REPLY);
        var d = new AnalyzeService(null, null, "rule").followUp(items, "en");

        assertFalse(d.text().contains("flat fee only"));          // 고정비, 수수료 여부
        assertFalse(d.text().contains("exact date"));             // 게시일
        assertFalse(d.text().contains("receive payment"));        // 지급 시점, 방법
        assertFalse(d.text().contains("results such as views"));  // 성과 공유
        assertFalse(d.text().contains("own ads"));                // 거절한 재사용
        assertTrue(d.text().contains("shipping address"));        // 정말 빠진 것만
        assertEquals(4, d.questions().size());
    }

    @Test
    void 금액이_있으면_금액을_묻지_않고_동의만_확인한다() {
        var items = List.of(new ConditionItem("보수", "제안됨", "고정비는 800달러로 드리려고 해요."));
        var d = new AnalyzeService(null, null, "rule").followUp(items, "en");

        assertTrue(d.text().contains("okay with the $800 fee"));
        assertFalse(d.text().contains("Do you have an amount in mind"));
    }
}

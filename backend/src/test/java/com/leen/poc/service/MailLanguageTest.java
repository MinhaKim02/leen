package com.leen.poc.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import com.leen.poc.dto.ConditionItem;

import static org.junit.jupiter.api.Assertions.*;

class MailLanguageTest {

    @Test
    void 일본은_일본어_나머지는_영어() {
        assertEquals("ja", MailLanguage.ofCountry("JP"));
        assertEquals("en", MailLanguage.ofCountry("US"));
        assertEquals("en", MailLanguage.ofCountry("ID"));
        assertEquals("en", MailLanguage.ofCountry(null));
        assertEquals("ja", MailLanguage.ofCountry("일본"), "추천 화면의 한국어 나라 이름으로 와도 일본어로 쓴다");
    }

    @Test
    void 답장에_쓴_말을_따르고_한국어면_나라_기준() {
        assertEquals("ja", MailLanguage.forReply("ご連絡ありがとうございます。", "en"));
        assertEquals("en", MailLanguage.forReply("Thanks for reaching out!", "ja"));
        assertEquals("ja", MailLanguage.forReply("답장 번역본입니다", "ja"));
    }

    @Test
    void 일본어_질문은_조건_12가지를_모두_가진다() {
        assertEquals(Fields.QUESTIONS.keySet(), Fields.QUESTIONS_JA.keySet());
    }

    @Test
    void 다시_물어볼_메일을_일본어로_쓴다() {
        AnalyzeService s = new AnalyzeService(null, null, "rule");
        var d = s.followUp(List.of(new ConditionItem("게시 일정", "불명확", "来月"), new ConditionItem("보수", "확정", "5万円")), "ja");
        assertTrue(d.text().contains("公開日は具体的に何日"));
        assertFalse(d.text().contains("報酬を確定"));
        assertTrue(d.ko().contains("게시 날짜"));
    }
}

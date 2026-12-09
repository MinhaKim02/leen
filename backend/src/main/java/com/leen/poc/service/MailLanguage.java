package com.leen.poc.service;

/**
 * 크리에이터에게 보내는 메일을 어느 나라 말로 쓸지 정한다.
 * 일본은 일본어, 그 밖의 나라(미국, 동남아 등)는 영어. 한국어는 브랜드 담당자가 내용을 확인하는 번역으로만 쓴다.
 * 크리에이터가 답장을 보냈다면 그 답장에 쓴 말을 따른다.
 */
public final class MailLanguage {

    public static final String EN = "en";
    public static final String JA = "ja";

    /** 크리에이터 나라 코드(JP, US, SEA, ID 등)나 화면에 쓰는 한국어 이름(일본, 미국 등)으로 정한다 */
    public static String ofCountry(String country) {
        return "JP".equalsIgnoreCase(country) || "일본".equals(country) ? JA : EN;
    }

    /** 글에 쓰인 말: 가나가 있으면 ja, 한글이 있으면 ko, 아니면 en */
    public static String detect(String body) {
        if (body == null) return EN;
        if (body.codePoints().anyMatch(cp -> (cp >= 0x3040 && cp <= 0x30FF))) return JA;
        if (body.codePoints().anyMatch(cp -> cp >= 0xAC00 && cp <= 0xD7A3)) return "ko";
        return EN;
    }

    /** 받은 답장의 말을 따르되, 한국어로 붙여넣은 경우(번역본 등)는 나라 기준으로 돌아간다 */
    public static String forReply(String reply, String fallback) {
        String d = detect(reply);
        return "ko".equals(d) ? fallback : d;
    }

    private MailLanguage() {}
}

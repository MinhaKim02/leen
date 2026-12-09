package com.leen.poc.service;

import com.leen.poc.dto.ConditionItem;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 규칙 기반 분석기 (API 키 없이 동작하는 기본 모드).
 *
 * 1. 원문을 메일 단위, 문장 단위로 자른다. "[메일 1] 브랜드 → 크리에이터" 같은 머리줄이 있으면 누가 쓴 메일인지 기억한다.
 *    머리줄이 없으면 크리에이터가 보낸 답장 한 통으로 본다.
 * 2. 조건마다 가장 최근 메일부터 거꾸로 보면서, 정해 둔 키워드가 들어간 첫 문장을 근거 문장으로 잡는다.
 *    (나중에 한 말이 앞서 한 말을 덮는다. 한 메일 안에서는 키워드가 앞에 있을수록 우선순위가 높다)
 * 3. 상태
 *    - 빠짐(미언급): 근거 문장이 없음
 *    - 불가: "not included", "안 돼요"처럼 하지 않기로 한 것. 빠진 게 아니라 정해진 조건이다
 *    - 불명확: "검토 중", "next month"처럼 아직 정하지 못함
 *    - 제안됨: 브랜드만 말했고 크리에이터가 아직 답하지 않음
 *    - 확정(동의함): 크리에이터가 적었거나 동의함
 */
@Component
public class RuleBasedAnalyzer implements Analyzer {

    private static final Map<String, List<String>> KEYWORDS = new LinkedHashMap<>();
    static {
        KEYWORDS.put("제품", List.of("신제품", "세럼", "선크림", "크림", "토너", "앰플", "클렌저", "serum", "sunscreen", "toner", "ampoule", "cleanser", "moisturizer",
                "美容液", "日焼け止め", "化粧水", "クレンジング"));
        KEYWORDS.put("협업 방식", List.of("협업 방식", "유료 광고", "무상 협찬", "협찬", "고정비", "어필리에이트", "수수료", "flat fee", "fixed fee", "affiliate", "commission", "gifted", "paid partnership",
                "固定", "報酬のみ", "手数料", "アフィリエイト"));
        KEYWORDS.put("국가와 판매 채널", List.of("아마존", "쇼피", "큐텐", "올리브영", "판매 채널", "미국", "일본", "동남아", "amazon", "shopee", "qoo10", "olive young", "tiktok shop",
                "楽天", "販売先"));
        KEYWORDS.put("콘텐츠 형식과 수량", List.of("스토리", "릴스", "쇼츠", "영상 1", "영상 2", "게시물", "video", "stories", "story", "reel", "shorts",
                "動画", "ストーリー", "リール"));
        KEYWORDS.put("게시 일정", List.of("게시일", "게시 날짜", "게시는", "업로드", "게시 일정", "post on", "posting on", "post it", "post date", "posting date", "go live", "goes live", "publish", "upload",
                "公開日", "投稿日", "に公開", "に投稿"));
        KEYWORDS.put("보수", List.of("고정비", "원고료", "보수", "달러", "만 원", "my rate", "rate is", "fee", "$", "usd",
                "報酬", "料金", "円"));
        KEYWORDS.put("샘플 발송", List.of("샘플", "특송", "보내드", "발송", "배송", "sample", "ship", "shipping", "address",
                "サンプル", "発送", "送り先", "住所"));
        KEYWORDS.put("필수 포함 내용", List.of("꼭 넣", "필수", "반드시 포함", "꼭 언급", "must include", "talking points", "key points", "key messages", "mention",
                "必ず入れ", "必須"));
        KEYWORDS.put("금지 표현과 광고 표기", List.of("광고 표기", "광고 표시", "#ad", "금지", "피해 주", "쓰지 말", "disclos", "#sponsored", "avoid",
                "#pr", "広告表記", "ステマ"));
        KEYWORDS.put("2차 활용 권한", List.of("2차 활용", "2차 사용", "재사용", "광고로 다시", "사용권", "라이선스", "usage rights", "whitelist", "repurpose", "reus", "licens", "use the video", "in your ads",
                "二次利用", "二次使用"));
        KEYWORDS.put("정산 방식과 시점", List.of("정산", "지급", "입금", "송금", "계좌", "페이팔", "payment", "pay by", "pay within", "bank transfer", "paypal", "invoice", "wire", "get paid", "be paid",
                "振込", "支払", "お支払い"));
        KEYWORDS.put("성과 공유", List.of("성과", "인사이트", "조회수", "리포트", "insights", "analytics", "performance", "stats", "results", "share views", "views and clicks", "clicks",
                "再生数", "インサイト", "結果を共有"));
    }

    // 하지 않기로 한 표현: 빠진 게 아니라 "불가"로 정해진 것
    private static final List<String> REFUSE = List.of(
            "not included", "isn't included", "is not part", "not allowed", "not available", "not possible", "no reuse", "don't allow", "do not allow",
            "i don't do", "i do not do", "not something i do", "only organic",
            "불가", "안 됩니다", "안 돼요", "어렵습니다", "어려워요", "포함되지 않", "하지 않",
            "不可", "できません", "含まれません", "お受けできません");

    // 이 표현이 근거 문장에 있으면 아직 확정되지 않은 것으로 본다.
    private static final List<String> UNSURE = List.of(
            "검토", "확인 중", "상의", "논의", "예정", "방향으로", "미정", "추후",
            "다시 말씀", "궁금", "?",
            "maybe", "not sure", "tbd", "let me check", "might", "flexible", "depending",
            "検討", "未定", "？");

    // 날짜가 모호한 표현은 "게시 일정" 항목에서만 따로 본다.
    // (같은 문장에 콘텐츠 수량이 같이 있어도 콘텐츠 항목까지 불명확이 되지 않게)
    private static final List<String> VAGUE_DATE = List.of("주간", "쯤", "중순", "초순", "말쯤", "이내",
            "sometime", "next month", "around", "early ", "late ", "week of", "来月", "頃", "ごろ");

    record Sentence(String text, boolean brand, int mail) {}

    @Override
    public List<ConditionItem> analyze(String text) {
        List<Sentence> sentences = splitSentences(text);
        List<ConditionItem> result = new ArrayList<>();

        for (Map.Entry<String, List<String>> entry : KEYWORDS.entrySet()) {
            String field = entry.getKey();
            Sentence s = find(sentences, entry.getValue());

            String status;
            if (s == null) {
                status = "빠짐";
            } else if (containsAny(s.text(), REFUSE)) {
                status = "불가";
            } else if (containsAny(s.text(), UNSURE)
                    || (field.equals("게시 일정") && containsAny(s.text(), VAGUE_DATE))) {
                status = "불명확";
            } else {
                status = s.brand() ? "제안됨" : "확정";
            }
            result.add(new ConditionItem(field, status, s == null ? "" : s.text()));
        }
        return result;
    }

    // 줄바꿈이나 . ! ? 。 뒤를 기준으로 문장을 나눈다. "[메일 1] 브랜드 → 크리에이터" 머리줄은 쓴 사람만 기억하고 버린다.
    static List<Sentence> splitSentences(String text) {
        List<Sentence> out = new ArrayList<>();
        boolean brand = false;
        int mail = 0;
        for (String line : text.split("\\R")) {
            String t = line.trim();
            if (t.startsWith("[")) {
                mail++;
                // "브랜드 → 크리에이터"면 브랜드가 쓴 메일, "크리에이터 → 브랜드"면 크리에이터 답장
                int arrow = t.indexOf('→');
                String from = arrow > 0 ? t.substring(0, arrow) : t;
                if (from.contains("브랜드")) brand = true;
                else if (from.contains("크리에이터")) brand = false;
                continue;
            }
            for (String s : t.split("(?<=[.!?])\\s+|(?<=[。！？])")) {
                if (!s.isBlank()) out.add(new Sentence(s.trim(), brand, mail));
            }
        }
        return out;
    }

    // 가장 최근 메일부터, 그 메일 안에서는 키워드 우선순위 순서대로 키워드가 들어간 첫 문장을 찾는다.
    private Sentence find(List<Sentence> sentences, List<String> keywords) {
        int last = sentences.stream().mapToInt(Sentence::mail).max().orElse(0);
        for (int mail = last; mail >= 0; mail--) {
            for (String keyword : keywords) {
                String k = keyword.toLowerCase(Locale.ROOT);
                for (Sentence s : sentences) {
                    if (s.mail() == mail && s.text().toLowerCase(Locale.ROOT).contains(k)) return s;
                }
            }
        }
        return null;
    }

    private boolean containsAny(String s, List<String> words) {
        String lower = s.toLowerCase(Locale.ROOT);
        return words.stream().anyMatch(w -> lower.contains(w.toLowerCase(Locale.ROOT)));
    }
}

package com.leen.poc.service;

import com.leen.poc.dto.AnalyzeResponse;
import com.leen.poc.dto.ConditionItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 서비스: 실제 일을 하는 곳.
 * 1. 어떤 분석기(규칙 / LLM)를 쓸지 고른다.
 * 2. LLM이 원문에 없는 문장을 지어냈으면 "확정"을 "불명확"으로 낮춘다.
 * 3. 아직 정해지지 않은 항목(미언급, 불명확, 제안됨)으로 확인 질문과 메시지 초안을 만든다. 동의함, 불가는 묻지 않는다.
 */
@Service
public class AnalyzeService {

    private final RuleBasedAnalyzer ruleAnalyzer;
    private final ClaudeAnalyzer claudeAnalyzer;
    private final String mode;

    public AnalyzeService(RuleBasedAnalyzer ruleAnalyzer,
                          ClaudeAnalyzer claudeAnalyzer,
                          @Value("${leen.mode}") String mode) {
        this.ruleAnalyzer = ruleAnalyzer;
        this.claudeAnalyzer = claudeAnalyzer;
        this.mode = mode;
    }

    public String mode() {
        return useLlm() ? "llm" : "rule";
    }

    private boolean useLlm() {
        return "llm".equalsIgnoreCase(mode) && claudeAnalyzer.hasKey();
    }

    public AnalyzeResponse analyze(String text) {
        List<ConditionItem> items;
        String usedMode;

        if (useLlm()) {
            try {
                items = verifyQuotes(claudeAnalyzer.analyze(text), text);
                usedMode = "llm";
            } catch (RuntimeException e) {
                // LLM이 실패해도 데모가 멈추지 않도록 규칙 기반으로 대신 돌린다.
                System.err.println(e.getMessage());
                items = ruleAnalyzer.analyze(text);
                usedMode = "rule (LLM 실패로 대체)";
            }
        } else {
            items = ruleAnalyzer.analyze(text);
            usedMode = "rule";
        }

        String lang = MailLanguage.forReply(text, MailLanguage.EN);
        Draft d = followUp(items, lang);
        return new AnalyzeResponse(usedMode, items, d.questions(), d.ko(), d.text(), lang);
    }

    /** 원문에서 12가지 조건만 뽑는다 (대화 화면에서 메일 한 통씩 저장할 때). 어떤 방식을 썼는지도 함께 */
    public Result conditions(String text) {
        if (useLlm()) {
            try {
                return new Result("llm", verifyQuotes(claudeAnalyzer.analyze(text), text));
            } catch (RuntimeException e) {
                System.err.println(e.getMessage());
            }
        }
        return new Result("rule", ruleAnalyzer.analyze(text));
    }

    public record Result(String mode, List<ConditionItem> items) {}
    /** text: 크리에이터에게 보낼 메일(lang 말로), ko: 담당자가 확인하는 한국어 번역 */
    public record Draft(List<String> questions, String ko, String text) {}

    // 금액: $800, 800달러, 1,500 USD, 50만 원, 5万円
    private static final Pattern AMOUNT = Pattern.compile(
            "\\$\\s?[\\d,]+(?:\\.\\d+)?|[\\d,.]+\\s?(?:달러|dollars?|usd|만\\s?원|원|万円|円)", Pattern.CASE_INSENSITIVE);

    // 영어 메일에서는 "800달러"를 "$800"로 쓴다
    static String inDollars(String a) {
        if (a.startsWith("$")) return a;
        String n = a.replaceAll("[^\\d,.]", "");
        return a.matches("(?i).*(달러|dollar|usd).*") && !n.isEmpty() ? "$" + n : a;
    }

    /** 정해진 조건: 동의함(확정)이거나, 하지 않기로 한 것(불가). 다시 묻지 않는다 */
    public static boolean decided(String status) {
        return "확정".equals(status) || "불가".equals(status);
    }

    /**
     * 정해지지 않은 조건으로 다시 물어볼 메일 초안을 크리에이터 말(lang: en, ja)과 한국어로 만든다.
     * - 동의함, 불가: 묻지 않는다
     * - 금액이 적힌 보수: 금액을 다시 묻지 않고 그 금액에 동의하는지만 묻는다
     * - 제안됨: 우리가 제안한 내용에 동의하는지만 묻는다
     * - 미언급, 불명확: 원래 질문
     */
    public Draft followUp(List<ConditionItem> items, String lang) {
        boolean ja = MailLanguage.JA.equals(lang);
        List<String> questions = new ArrayList<>();
        List<String> local = new ArrayList<>();
        for (ConditionItem item : items) {
            if (decided(item.status())) continue;
            String f = item.field();
            Matcher amount = "보수".equals(f) && item.quote() != null ? AMOUNT.matcher(item.quote()) : null;
            if (amount != null && amount.find()) {
                String a = amount.group().strip();
                questions.add("말씀 나눈 " + a + "로 진행해도 괜찮으신지 확인 부탁드려요.");
                local.add(ja ? "お話しした" + a + "で進めてよろしいか、ご確認いただけますか？"
                        : "Could you confirm you're okay with the " + inDollars(a) + " fee we discussed?");
            } else if ("제안됨".equals(item.status())) {
                questions.add(f + "은(는) 제안드린 대로 괜찮으실까요?");
                local.add(ja ? "ご提案した" + Fields.NAMES_JA.getOrDefault(f, f) + "でよろしいでしょうか？"
                        : "Could you confirm the " + Fields.NAMES_EN.getOrDefault(f, f) + " we suggested works for you?");
            } else {
                questions.add(Fields.QUESTIONS.getOrDefault(f, f + "을(를) 확인하고 싶어요."));
                local.add(ja ? Fields.QUESTIONS_JA.getOrDefault(f, f + "について確認させてください。")
                        : Fields.QUESTIONS_EN.getOrDefault(f, "Could we confirm " + f + "?"));
            }
        }
        return new Draft(questions, buildMessage(questions), ja ? buildMessageJa(local) : buildMessageEn(local));
    }

    // LLM이 준 근거 문장이 원문에 실제로 없으면 믿지 않는다.
    private List<ConditionItem> verifyQuotes(List<ConditionItem> items, String text) {
        String source = normalize(text);
        return items.stream().map(item -> {
            boolean found = item.quote().isBlank() || source.contains(normalize(item.quote()));
            if (!found && "확정".equals(item.status())) {
                return new ConditionItem(item.field(), "불명확", item.quote());
            }
            return item;
        }).toList();
    }

    private String normalize(String s) {
        return s.replaceAll("\\s+", "").replaceAll("[\"'“”‘’]", "");
    }

    private String buildMessage(List<String> questions) {
        if (questions.isEmpty()) {
            return "답장 감사해요! 말씀해 주신 조건으로 모두 정리됐어요. 정리한 내용을 따로 보내 드릴 테니 한 번만 확인 부탁드려요.";
        }
        StringBuilder sb = new StringBuilder("답장 감사해요! 말씀해 주신 내용으로 정리해 보니 몇 가지만 더 여쭤보면 될 것 같아요.\n\n");
        for (int i = 0; i < questions.size(); i++) {
            sb.append(i + 1).append(") ").append(questions.get(i)).append("\n");
        }
        sb.append("\n이 부분만 알려 주시면 정리한 조건을 한 번에 보내 드릴게요. 감사합니다.");
        return sb.toString();
    }

    private String buildMessageJa(List<String> questions) {
        if (questions.isEmpty()) {
            return "ご返信ありがとうございます！必要な内容はすべてそろいました。合意した内容を簡単にまとめてお送りしますので、ご確認をお願いいたします。";
        }
        StringBuilder sb = new StringBuilder("ご返信ありがとうございます！いただいた内容を整理したところ、あと少しだけ確認させていただきたい点があります。\n\n");
        for (int i = 0; i < questions.size(); i++) {
            sb.append(i + 1).append(") ").append(questions.get(i)).append("\n");
        }
        sb.append("\nこちらを教えていただけましたら、まとめた条件を改めてお送りします。どうぞよろしくお願いいたします。");
        return sb.toString();
    }

    private String buildMessageEn(List<String> questions) {
        if (questions.isEmpty()) {
            return "Thanks so much! We have everything we need. I'll send a short summary of what we agreed on, so please give it a quick look.";
        }
        StringBuilder sb = new StringBuilder("Thanks so much for getting back to us! Just a few more things so we can lock in the details:\n\n");
        for (int i = 0; i < questions.size(); i++) {
            sb.append(i + 1).append(") ").append(questions.get(i)).append("\n");
        }
        sb.append("\nOnce we have these, we'll send over a short summary so we're both on the same page. Thank you!");
        return sb.toString();
    }
}

package com.leen.poc.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 12개 협업 조건과, 비어 있거나 애매할 때 상대에게 물어볼 질문.
// 순서를 지키려고 LinkedHashMap을 쓴다.
public final class Fields {

    public static final Map<String, String> QUESTIONS = new LinkedHashMap<>();
    static {
        // 브랜드 담당자가 크리에이터에게 보내는 말투로 쓴다
        QUESTIONS.put("제품", "어떤 제품으로 진행할지 다시 한번 맞춰 볼까요?");
        QUESTIONS.put("협업 방식", "고정 보수만 드릴지, 링크 판매 수수료도 함께 드릴지 정하고 싶어요. 어느 쪽이 편하세요?");
        QUESTIONS.put("국가와 판매 채널", "어느 나라 시청자를 기준으로, 어떤 판매처 링크를 걸지 맞춰 볼까요?");
        QUESTIONS.put("콘텐츠 형식과 수량", "영상과 스토리를 각각 몇 개 올려 주실 수 있을까요?");
        QUESTIONS.put("게시 일정", "게시 날짜는 정확히 며칠로 잡으면 될까요?");
        QUESTIONS.put("보수", "보수 금액을 확정하고 싶은데, 생각하신 금액이 있을까요?");
        QUESTIONS.put("샘플 발송", "제품을 보내 드릴 주소와 받기 편한 날짜를 알려 주세요.");
        QUESTIONS.put("필수 포함 내용", "영상에 꼭 들어가야 할 문구를 따로 정리해서 보내 드려도 될까요?");
        QUESTIONS.put("금지 표현과 광고 표기", "광고 표기(#ad)는 어떻게 해 주실 수 있을까요?");
        QUESTIONS.put("2차 활용 권한", "영상을 저희 광고에도 써도 될지, 된다면 기간은 어느 정도가 괜찮으실까요?");
        QUESTIONS.put("정산 방식과 시점", "보수는 게시 후 언제, 어떤 방법으로 받으시는 게 편하세요?");
        QUESTIONS.put("성과 공유", "게시하고 일주일쯤 뒤에 조회수 같은 성과를 공유해 주실 수 있을까요?");
    }

    // 같은 질문의 영어 버전. 해외 크리에이터에게는 이쪽을 보낸다.
    public static final Map<String, String> QUESTIONS_EN = new LinkedHashMap<>();
    static {
        QUESTIONS_EN.put("제품", "Could we confirm which product this collaboration will feature?");
        QUESTIONS_EN.put("협업 방식", "Would you prefer a flat fee only, or a flat fee plus commission on link sales?");
        QUESTIONS_EN.put("국가와 판매 채널", "Which audience region should we focus on, and which store link should we use?");
        QUESTIONS_EN.put("콘텐츠 형식과 수량", "How many videos and stories would you be able to post?");
        QUESTIONS_EN.put("게시 일정", "Which exact date works best for the post?");
        QUESTIONS_EN.put("보수", "We'd like to settle the fee. Do you have an amount in mind?");
        QUESTIONS_EN.put("샘플 발송", "Could you share a shipping address and a good date to receive the product?");
        QUESTIONS_EN.put("필수 포함 내용", "May we send you a short list of points that should appear in the video?");
        QUESTIONS_EN.put("금지 표현과 광고 표기", "How would you like to handle the ad disclosure (#ad)?");
        QUESTIONS_EN.put("2차 활용 권한", "Would it be okay for us to use the video in our own ads? If so, for how long?");
        QUESTIONS_EN.put("정산 방식과 시점", "When and how would you like to receive payment after posting?");
        QUESTIONS_EN.put("성과 공유", "Could you share results such as views about a week after posting?");
    }

    // 일본 크리에이터에게 보내는 일본어 버전. 광고 표기는 일본 관행에 맞춰 #PR
    public static final Map<String, String> QUESTIONS_JA = new LinkedHashMap<>();
    static {
        QUESTIONS_JA.put("제품", "今回ご紹介いただく製品をもう一度確認させてください。");
        QUESTIONS_JA.put("협업 방식", "固定の報酬のみか、リンク経由の販売手数料もあわせるか、どちらがご希望ですか？");
        QUESTIONS_JA.put("국가와 판매 채널", "どの国の視聴者を中心に、どの販売先のリンクを掲載するか確認させてください。");
        QUESTIONS_JA.put("콘텐츠 형식과 수량", "動画とストーリーをそれぞれ何本投稿いただけますか？");
        QUESTIONS_JA.put("게시 일정", "公開日は具体的に何日にすればよろしいでしょうか？");
        QUESTIONS_JA.put("보수", "報酬を確定したいのですが、ご希望の金額はありますか？");
        QUESTIONS_JA.put("샘플 발송", "製品の送り先住所と、受け取りやすい日を教えてください。");
        QUESTIONS_JA.put("필수 포함 내용", "動画に必ず入れていただきたい内容を別途まとめてお送りしてもよろしいですか？");
        QUESTIONS_JA.put("금지 표현과 광고 표기", "広告表記（#PR）はどのようにしていただけますか？");
        QUESTIONS_JA.put("2차 활용 권한", "動画を弊社の広告にも使用してよろしいですか？可能な場合、期間はどのくらいが良いでしょうか？");
        QUESTIONS_JA.put("정산 방식과 시점", "公開後、報酬はいつ、どの方法でお受け取りになりたいですか？");
        QUESTIONS_JA.put("성과 공유", "公開から1週間ほど後に、再生数などの結果を共有いただけますか？");
    }

    // 조건 이름 (제안한 내용에 동의하는지 물을 때 쓴다)
    public static final Map<String, String> NAMES_EN = Map.ofEntries(
            Map.entry("제품", "product"), Map.entry("협업 방식", "collaboration type"), Map.entry("국가와 판매 채널", "target region and store link"),
            Map.entry("콘텐츠 형식과 수량", "content format and number of posts"), Map.entry("게시 일정", "posting date"), Map.entry("보수", "fee"),
            Map.entry("샘플 발송", "product shipping plan"), Map.entry("필수 포함 내용", "key points for the video"), Map.entry("금지 표현과 광고 표기", "ad disclosure"),
            Map.entry("2차 활용 권한", "usage rights for our ads"), Map.entry("정산 방식과 시점", "payment terms"), Map.entry("성과 공유", "results sharing"));
    public static final Map<String, String> NAMES_JA = Map.ofEntries(
            Map.entry("제품", "製品"), Map.entry("협업 방식", "ご依頼の形式"), Map.entry("국가와 판매 채널", "対象の国と販売先"),
            Map.entry("콘텐츠 형식과 수량", "コンテンツの形式と本数"), Map.entry("게시 일정", "公開日"), Map.entry("보수", "報酬"),
            Map.entry("샘플 발송", "製品の発送"), Map.entry("필수 포함 내용", "動画に入れていただきたい内容"), Map.entry("금지 표현과 광고 표기", "広告表記"),
            Map.entry("2차 활용 권한", "二次利用"), Map.entry("정산 방식과 시점", "お支払い条件"), Map.entry("성과 공유", "結果の共有"));

    public static List<String> names() {
        return List.copyOf(QUESTIONS.keySet());
    }

    private Fields() {}
}

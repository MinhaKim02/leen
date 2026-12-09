package com.leen.poc.service;

import com.leen.poc.domain.Campaign;

import java.util.Map;

/**
 * 첫 제안 메일 초안. 짧게, 그 사람 영상을 짚어 말하고, 예산을 먼저 밝히고, 답하기 쉬운 질문 세 가지(보수, 게시 날짜, 2차 활용)로 끝낸다.
 * [브랜드 이름]처럼 대괄호 칸은 사용자가 채운다.
 * 제안 내용(제품 이름, 제품 링크, 홍보 영상 링크, 제안 가격)을 정했으면 그 칸은 정한 값으로 채워서 쓴다.
 * 가격을 정했으면 "예산은 이 정도"가 아니라 "이 금액을 드리고 싶다"고 먼저 제안하고, 첫 질문도 그 금액이 괜찮은지로 바꾼다.
 * 보낼 메일(text)은 크리에이터 나라 말(영어, 일본어)로, 한국어(ko)는 담당자가 내용을 확인하는 번역이다.
 */
final class Proposal {

    private static final Map<String, String> CAT_EN = Map.of(
            "skincare", "skincare", "sunscreen", "sunscreen", "cleansing", "cleanser", "makeup", "makeup");
    private static final Map<String, String> COUNTRY_EN = Map.of("US", "the US", "JP", "Japan", "SEA", "Southeast Asia");
    private static final Map<String, String> COUNTRY_KO = Map.of("US", "미국", "JP", "일본", "SEA", "동남아");
    private static final Map<String, String> CAT_JA = Map.of(
            "skincare", "スキンケア", "sunscreen", "日焼け止め", "cleansing", "クレンジング", "makeup", "メイク");

    static String subject(Campaign c, String lang) {
        if (MailLanguage.JA.equals(lang)) return "韓国の" + CAT_JA.getOrDefault(c.getProductCategory(), "コスメ") + "ブランド[Brand]よりPRのご相談";
        return "Paid collab with [Brand], a Korean " + CAT_EN.getOrDefault(c.getProductCategory(), "beauty") + " brand";
    }

    static String reply(Campaign c, String lang) {
        return "Re: " + subject(c, lang);
    }

    /** 첫 메일 전에 정한 제안 내용. 정하지 않은 값은 null */
    record Offer(String productName, String productUrl, String videoUrl, Long amount, String currency) {
        static final Offer NONE = new Offer(null, null, null, null, null);
        boolean priced() { return amount != null; }
    }

    /** 메일 말에 맞는 돈 단위. 일본어 메일은 엔, 나머지는 달러 */
    static String currency(String lang) {
        return MailLanguage.JA.equals(lang) ? "JPY" : "USD";
    }

    /** 추정 단가를 메일 말의 돈으로 바꾼 값. 제안 가격 칸에 미리 넣어 둔다 */
    static long suggest(int priceThousandKrw, String currency) {
        return "JPY".equals(currency) ? jpy(priceThousandKrw) : usd(priceThousandKrw);
    }

    static String moneyEn(long amount, String currency) {
        return "JPY".equals(currency) ? "¥%,d".formatted(amount) : "$%,d".formatted(amount);
    }

    static String moneyKo(long amount, String currency) {
        return "JPY".equals(currency) ? "%,d엔".formatted(amount) : "%,d달러".formatted(amount);
    }

    private static boolean has(String s) { return s != null && !s.isBlank(); }

    // 일본 크리에이터에게는 엔으로 밝힌다. 1만 엔 단위
    private static long jpy(int priceThousandKrw) {
        return Math.max(10_000, Math.round(priceThousandKrw * 1000 / 9.5 / 10_000) * 10_000);
    }

    // 예산은 먼저 밝힌다 (보수를 숨기면 답장이 줄어든다). 추정 단가를 달러로 바꿔 50 단위로 맞춘 값을 칸에 넣어 둔다
    private static long usd(int priceThousandKrw) {
        return Math.max(100, Math.round(priceThousandKrw * 1000 / 1400.0 / 50) * 50);
    }

    static ConversationService.Draft draft(ShortlistService.ItemView item, Campaign c, String lang) {
        return draft(item, c, lang, Offer.NONE);
    }

    static ConversationService.Draft draft(ShortlistService.ItemView item, Campaign c, String lang, Offer o) {
        String cat = CAT_EN.getOrDefault(c.getProductCategory(), "beauty");
        String catJa = CAT_JA.getOrDefault(c.getProductCategory(), "コスメ");
        String yen = o.priced() && "JPY".equals(o.currency()) ? "%,d円".formatted(o.amount()) : null;
        String ja = """
                %s様

                はじめまして。韓国の%sブランド[Brand]の[お名前]と申します。[印象に残った動画]を拝見し、%s様の視聴者の皆さまこそ私たちが届けたい方々だと感じてご連絡しました。

                %sをご紹介いただくYouTube動画1本をご依頼したいと考えています。%s製品は事前にお送りします。4週間以内に公開していただけると嬉しいです。

                ご興味がありましたら、次の3点を教えていただけますか。
                1) %s
                2) ご都合のよい公開日
                3) 動画を弊社の広告に二次利用してもよいか、その場合の期間

                %s

                どうぞよろしくお願いいたします。
                [お名前]
                [Brand]
                """.formatted(item.name(), catJa, item.name(),
                has(o.productName()) ? "新しい%s製品「%s」".formatted(catJa, o.productName().strip()) : "新しい%s製品".formatted(catJa),
                yen != null ? "動画1本につき%sをお支払いしたいと考えており、".formatted(yen) : "ご予算は[%,d円]ほどで、".formatted(jpy(item.price())),
                yen != null ? "%sでお受けいただけるか、難しい場合は動画1本あたりの料金".formatted(yen) : "動画1本あたりの料金",
                materials(o, "製品はこちらからご覧いただけます：", "製品紹介動画：", "[ウェブサイトまたはInstagram]"));
        String where = COUNTRY_EN.getOrDefault(c.getTargetCountry(), "your region");
        String en = """
                Hi %s,

                I'm [Your name] from [Brand], a Korean %s brand. I really enjoyed [a video of yours you liked], and your viewers in %s are exactly who we'd love to reach.

                We'd like to sponsor one YouTube video featuring %s. %s, and we'll ship the product to you first. We're hoping the video can go up within the next 4 weeks.

                If this sounds good, could you let me know:
                1) %s
                2) A posting date that works for you
                3) Whether we may reuse the video in our own ads, and for how long

                %s

                Thanks,
                [Your name]
                [Brand]
                """.formatted(item.name(), cat, where,
                has(o.productName()) ? "%s, our new %s product".formatted(o.productName().strip(), cat) : "our new %s product".formatted(cat),
                o.priced() ? "We'd like to offer %s for the video".formatted(moneyEn(o.amount(), o.currency())) : "Our budget is around [$%,d]".formatted(usd(item.price())),
                o.priced() ? "Whether %s works for you, or your rate for one video".formatted(moneyEn(o.amount(), o.currency())) : "Your rate for one video",
                materials(o, "You can find our products here: ", "Here's a short video about the product: ", "[website or Instagram]"));

        String ko = """
                안녕하세요 %s 님,

                한국 %s 브랜드 [브랜드 이름]의 [이름]이에요. [인상 깊게 본 영상]을 재밌게 봤고, %s 시청자분들이 저희가 만나고 싶은 고객과 꼭 맞아서 연락드려요.

                이번에 나온 %s 제품으로 유료 영상 1개를 부탁드리고 싶어요. %s 제품은 먼저 보내 드릴게요. 4주 안에 올라가면 좋겠어요.

                괜찮으시면 아래 세 가지를 알려 주세요.
                1) %s
                2) 올리기 좋은 날짜
                3) 영상을 저희 광고에 다시 써도 되는지, 된다면 기간

                %s

                감사합니다.
                [이름]
                [브랜드 이름]
                """.formatted(item.name(), item.category(), COUNTRY_KO.getOrDefault(c.getTargetCountry(), "해외"),
                item.category(),
                o.priced() ? "보수는 영상 1개에 %s 정도를 드리려고 해요.".formatted(moneyKo(o.amount(), o.currency()))
                        : "예산은 [%s] 정도이고,".formatted(MailLanguage.JA.equals(lang) ? "%,d엔".formatted(jpy(item.price())) : "%,d달러".formatted(usd(item.price()))),
                o.priced() ? "이 금액이 괜찮으신지, 어렵다면 생각하시는 영상 1개 보수" : "영상 1개 보수",
                (has(o.productName()) ? "제품 이름: " + o.productName().strip() + "\n" : "")
                        + materials(o, "제품은 여기서 보실 수 있어요: ", "제품 소개 영상: ", "[웹사이트나 인스타그램]"));
        String text = MailLanguage.JA.equals(lang) ? ja : en;
        return new ConversationService.Draft(subject(c, lang), ko.strip(), text.strip(), lang);
    }

    /** 메일 끝에 붙는 자료 링크. 제품 링크가 없으면 채울 칸으로 남기고, 홍보 영상은 있을 때만 붙인다 */
    private static String materials(Offer o, String productLabel, String videoLabel, String blank) {
        String product = productLabel + (has(o.productUrl()) ? o.productUrl().strip() : blank);
        return has(o.videoUrl()) ? product + "\n" + videoLabel + o.videoUrl().strip() : product;
    }

    /** 첫 메일에 답이 없을 때 한 번만 보내는 짧은 메일. 부담 없이 거절할 수 있게 열어 둔다 */
    static ConversationService.Draft nudge(ShortlistService.ItemView item, Campaign c, String lang) {
        String cat = CAT_EN.getOrDefault(c.getProductCategory(), "beauty");
        String en = """
                Hi %s,

                Just following up on my note below about a paid video for our new %s product. If the timing doesn't work, no worries at all. A quick yes or no would really help us plan.

                Thanks,
                [Your name]
                """.formatted(item.name(), cat);
        String ko = """
                안녕하세요 %s 님,

                아래 메일로 %s 제품 유료 영상을 여쭤봤는데, 혹시 놓치셨을까 해서 다시 연락드려요. 일정이 어려우시면 괜찮아요. 된다, 안 된다만 알려 주셔도 큰 도움이 돼요.

                감사합니다.
                [이름]
                """.formatted(item.name(), item.category());
        String ja = """
                %s様

                先日お送りした新しい%s製品のPR動画のご相談について、念のため改めてご連絡いたしました。ご都合が合わない場合もまったく問題ございません。可否だけでもお知らせいただけますと大変助かります。

                どうぞよろしくお願いいたします。
                [お名前]
                """.formatted(item.name(), CAT_JA.getOrDefault(c.getProductCategory(), "コスメ"));
        String text = MailLanguage.JA.equals(lang) ? ja : en;
        return new ConversationService.Draft(reply(c, lang), ko.strip(), text.strip(), lang);
    }

    private Proposal() {}
}

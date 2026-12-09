package com.leen.poc.service;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Pattern;

/**
 * 영상 한 개를 읽고 세 가지를 판단한다. 모두 키워드 규칙이라 왜 그렇게 나왔는지 설명할 수 있다.
 *   1. 제품 분야: sunscreen, cleansing, makeup, skincare, beauty(뷰티 일반), fashion, other (앞에 있는 분야부터 확인)
 *   2. 광고 여부: 유튜브 "유료 광고 포함" 표시, 또는 제목, 설명의 #ad, sponsored, 광고, 협찬, 提供 같은 표현
 *   3. 언급된 K-뷰티 브랜드
 */
@Component
public class VideoClassifier {

    public record Result(String category, boolean sponsored, List<String> brands) {}

    // 더 구체적인 분야를 먼저 본다. 선크림 영상은 스킨케어 단어도 같이 나오기 때문.
    private static final LinkedHashMap<String, List<String>> CATEGORY = new LinkedHashMap<>();
    static {
        CATEGORY.put("sunscreen", List.of("sunscreen", "sun screen", "sunblock", "sun cream", "sun stick", "spf", "선크림", "선스틱", "선블록", "자외선", "日焼け止め", "uv cream", "chống nắng", "กันแดด", "tabir surya"));
        CATEGORY.put("cleansing", List.of("cleanser", "cleansing", "face wash", "double cleanse", "클렌징", "클렌저", "세안", "クレンジング", "洗顔", "sữa rửa mặt", "คลีนซิ่ง", "pembersih"));
        CATEGORY.put("makeup", List.of("makeup", "make up", "make-up", "foundation", "cushion", "lip tint", "lipstick", "mascara", "eyeshadow", "blush", "concealer", "메이크업", "쿠션", "틴트", "립스틱", "メイク", "リップ", "ファンデ", "trang điểm", "แต่งหน้า", "riasan",
                "eyeliner", "brow", "highlighter", "bronzer", "lip gloss", "lip balm", "grwm", "get ready with me", "eye look",
                "アイシャドウ", "アイライナー", "マスカラ", "まつげ", "まつ毛", "ラッシュ", "チーク", "コンシーラー", "下地", "ティント", "グロス", "眉",
                "son môi", "son bóng", "cây son", "đánh nền", "lớp nền", "ハイライト", "son kem", "review son", "phấn", "kẻ mắt", "má hồng", "kem nền",
                "ลิป", "อายแชโดว์", "รองพื้น", "มาสคาร่า", "บลัช", "คอนซีลเลอร์", "ทาปาก"));
        CATEGORY.put("skincare", List.of("skincare", "skin care", "serum", "toner", "essence", "moisturizer", "ampoule", "glass skin", "acne", "pimple", "retinol", "niacinamide", "cica", "skin routine", "vitamin c", "retinoid", "dermatologist", "sensitive skin", "dry skin", "oily skin", "pdrn", "peptide", "toner pad", "스킨케어", "세럼", "토너", "에센스", "앰플", "수분크림", "スキンケア", "保湿", "毛穴", "ニキビ", "美容液", "化粧水", "乳液", "chăm sóc da", "dưỡng da", "da mặt", "dưỡng sáng", "dưỡng ẩm", "kem dưỡng", "mụn", "สกินแคร์", "เซรั่ม", "บำรุงผิว", "ผิวหน้า", "ครีม", "สิว", "perawatan kulit",
                "sheet mask", "face mask", "azelaic", "salicylic", "glycolic", "acid", "undereye", "under eye", "dark circle", "bumps", "redness", "rosacea", "exfoliat", "pore", "hydrating", "barrier", "spf", "skin type", "wrinkle", "anti-aging", "anti aging", "dark spot", "hyperpigmentation",
                "パック", "シートマスク", "美肌", "肌荒れ", "肌", "角質", "シミ", "皮膚科", "美容皮膚",
                "tẩy da chết", "mặt nạ", "làn da", "lỗ chân lông", "trị mụn", "dưỡng",
                "ผิว", "มาส์ก", "รูขุมขน", "ฝ้า"));
        // 어느 분야인지는 모르지만 뷰티 영상인 것 (하울, 화장품 리뷰, 올리브영 등). 채널이 뷰티 채널인지 가릴 때 뷰티로 센다
        CATEGORY.put("beauty", List.of("beauty", "cosmetic", "k-beauty", "kbeauty", "olive young", "oliveyoung", "sephora", "ulta", "haul", "skin", "perfume", "fragrance", "hair care", "nail", "shampoo", "hair oil", "hand cream", "body lotion", "body care",
                "뷰티", "화장품", "올리브영", "コスメ", "美容", "化粧品", "オリーブヤング", "韓国コスメ", "香水", "ネイル", "シャンプー", "ヘアオイル", "ハンドクリーム", "ボディ", "正直レビュー", "ドラコス", "プチプラ", "デパコス",
                "mỹ phẩm", "làm đẹp", "nước hoa", "เครื่องสำอาง", "บิวตี้", "ความงาม", "น้ำหอม", "kecantikan"));
        CATEGORY.put("fashion", List.of("outfit", "fashion", "lookbook", "ootd", "try on", "try-on", "wardrobe", "패션", "코디", "룩북", "コーデ", "ファッション", "thời trang", "แฟชั่น"));
    }

    private static final List<Pattern> SPONSOR = List.of(
            Pattern.compile("(?i)(^|\\s)#(ad|ads|sponsored|pr|gifted|광고|협찬|提供|PR)(\\b|\\s|$)"),
            Pattern.compile("(?i)\\b(sponsored by|paid partnership|in partnership with|this video is sponsored|thanks to .{1,40} for sponsoring|gifted by|includes paid promotion)\\b"),
            Pattern.compile("(유료 ?광고|협찬|광고 포함|제품을 제공받)"),
            Pattern.compile("(提供|プロモーション|タイアップ|PR案件)"),
            Pattern.compile("(?i)(được tài trợ|ได้รับการสนับสนุน|disponsori|bersponsor)"));

    // 자주 나오는 K-뷰티 브랜드 (영문 표기 기준, 소문자로 비교)
    private static final Map<String, String> BRANDS = new LinkedHashMap<>();
    static {
        for (String b : List.of("COSRX", "Beauty of Joseon", "Anua", "Round Lab", "SKIN1004", "Torriden", "Laneige", "Innisfree",
                "Medicube", "Etude", "Missha", "Some By Mi", "Isntree", "Purito", "Dr.Jart+", "Sulwhasoo", "Rom&nd", "Peripera",
                "Clio", "Hince", "Banila Co", "Klairs", "Axis-Y", "Haruharu Wonder", "Mixsoon", "Numbuzin", "TIRTIR", "Biodance",
                "Abib", "Goodal", "Benton", "Heimish", "Illiyoon", "Aestura", "Ma:nyo", "Manyo", "Skinfood", "Mediheal", "VT Cosmetics",
                "d'Alba", "Dalba", "Holika Holika", "Tonymoly", "Nature Republic", "The Face Shop", "Hera", "Espoir", "Amuse",
                "Fwee", "Dasique", "Wakemake", "3CE", "AHC", "Celimax", "Aromatica", "Neogen", "Jumiso", "Pyunkang Yul", "Ample:N",
                "Make P:rem", "Bring Green", "Dr.G", "Cosnori", "Unove", "Kaja", "Glow Recipe", "Hanyul", "Iope", "Primera",
                "Leegeehaam", "Haruharu", "Thank You Farmer", "By Wishtrend", "Isoi", "Dear Klairs", "Belif", "Sioris", "Huxley")) {
            BRANDS.put(b.toLowerCase(Locale.ROOT), b.replace("Dalba", "d'Alba").replace("Manyo", "Ma:nyo").replace("Dear Klairs", "Klairs"));
        }
    }

    public Result classify(String title, String description, List<String> tags, boolean paidPlacement) {
        String text = (title + "\n" + String.join(" ", tags) + "\n" + description).toLowerCase(Locale.ROOT);
        return new Result(category(title, tags, description), paidPlacement || sponsored(title + "\n" + description), brands(text));
    }

    /**
     * 분야별로 키워드가 몇 번 나오는지 점수를 매긴다. 제목은 3점, 태그는 1점, 설명은 1점(분야마다 최대 2점).
     * 가장 높은 분야를 고르고, 동점이면 더 구체적인 분야(선크림 → 클렌징 → 색조 → 스킨케어 → 패션)를 고른다.
     * 설명란 끝의 고정 문구 하나만으로 분야가 정해지지 않도록, 제목이나 태그에 단서가 없으면 2점 이상이어야 한다.
     */
    String category(String title, List<String> tags, String description) {
        String t = title.toLowerCase(Locale.ROOT);
        String g = String.join(" ", tags).toLowerCase(Locale.ROOT);
        String d = description.toLowerCase(Locale.ROOT);
        String best = "other";
        int bestScore = 0;
        for (var e : CATEGORY.entrySet()) {
            if (e.getKey().equals("beauty")) continue;
            int score = score(e.getValue(), t, g, d);
            if (score > bestScore) { best = e.getKey(); bestScore = score; }
        }
        if (bestScore >= 2) return best;
        // 구체적인 분야가 안 보일 때만 "뷰티 일반"으로 본다 (K-뷰티 스킨케어 영상이 "뷰티"로 빠지지 않게)
        return score(CATEGORY.get("beauty"), t, g, d) >= 2 ? "beauty" : "other";
    }

    private static int score(List<String> keywords, String t, String g, String d) {
        int score = 0, inDesc = 0;
        for (String k : keywords) {
            if (t.contains(k)) score += 3;
            if (g.contains(k)) score += 1;
            if (d.contains(k)) inDesc++;
        }
        return score + Math.min(inDesc, 2);
    }

    // "광고 아님", "협찬받지 않았어요" 같은 부정문과 고정 안내 문구는 광고 표시로 보지 않는다
    private static final Pattern NOT_AD = Pattern.compile(
            "(?i)(not sponsored|isn't sponsored|no sponsor|non-sponsored|unsponsored|광고 아님|협찬 ?(아님|없|받지)|音源提供|場合があ|場合がござ|ではありません)");

    boolean sponsored(String text) {
        for (String line : text.split("\\R")) {
            if (NOT_AD.matcher(line).find()) continue;
            if (SPONSOR.stream().anyMatch(p -> p.matcher(line).find())) return true;
        }
        return false;
    }

    List<String> brands(String lower) {
        Set<String> found = new LinkedHashSet<>();
        BRANDS.forEach((k, v) -> {
            if (Pattern.compile("(^|[^a-z0-9])" + Pattern.quote(k) + "([^a-z0-9]|$)").matcher(lower).find()) found.add(v);
        });
        return new ArrayList<>(found);
    }
}

package com.leen.poc.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// 영상 제목, 설명, 태그만 보고 분야, 광고 여부, K-뷰티 브랜드를 제대로 뽑는지 확인한다.
class VideoClassifierTest {

    private final VideoClassifier classifier = new VideoClassifier();

    @Test
    void 선크림_광고_영상을_찾는다() {
        var r = classifier.classify("Best Korean sunscreen for oily skin",
                "Thanks to Beauty of Joseon for sponsoring this video #ad", List.of("kbeauty"), false);
        assertEquals("sunscreen", r.category());
        assertTrue(r.sponsored());
        assertTrue(r.brands().contains("Beauty of Joseon"));
    }

    @Test
    void 일본어_PR_표기를_광고로_본다() {
        var r = classifier.classify("韓国コスメ 化粧水 レビュー", "【PR】提供: Anua", List.of(), false);
        assertEquals("skincare", r.category());
        assertTrue(r.sponsored());
        assertTrue(r.brands().contains("Anua"));
    }

    @Test
    void 유튜브_유료광고_표시를_그대로_쓴다() {
        var r = classifier.classify("My everyday makeup look", "foundation and lipstick", List.of(), true);
        assertEquals("makeup", r.category());
        assertTrue(r.sponsored());
    }

    @Test
    void 패션_영상은_패션으로_분류하고_광고가_아니다() {
        var r = classifier.classify("Winter outfit haul", "my favorite coats and jeans", List.of("fashion"), false);
        assertEquals("fashion", r.category());
        assertFalse(r.sponsored());
        assertTrue(r.brands().isEmpty());
    }

    @Test
    void 일본어_베트남어_뷰티_영상도_분야를_찾는다() {
        assertEquals("makeup", classifier.classify("アイシャドウに迷ったら、まつげも", "", List.of(), false).category());
        assertEquals("makeup", classifier.classify("Top 4 cây son đỏ đẹp đón tết", "", List.of(), false).category());
        assertEquals("beauty", classifier.classify("KINUJO！ヘアオイルはどうなんだ #正直レビュー", "", List.of(), false).category());
    }

    @Test
    void 여행_영상은_뷰티가_아니다() {
        assertEquals("other", classifier.classify("今の明洞 韓国ソウル旅行 完全ガイド", "", List.of(), false).category());
    }
}

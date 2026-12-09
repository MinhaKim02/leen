package com.leen.poc.controller;

import com.leen.poc.dto.RecommendRequest;
import com.leen.poc.dto.Recommendation;
import com.leen.poc.repository.CollectionRunRepository;
import com.leen.poc.repository.ContentRepository;
import com.leen.poc.repository.CreatorAccountRepository;
import com.leen.poc.service.RecommendService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RecommendController {

    private final RecommendService recommendService;
    private final CreatorAccountRepository accounts;
    private final ContentRepository contents;
    private final CollectionRunRepository runs;

    public RecommendController(RecommendService recommendService, CreatorAccountRepository accounts,
                               ContentRepository contents, CollectionRunRepository runs) {
        this.recommendService = recommendService;
        this.accounts = accounts;
        this.contents = contents;
        this.runs = runs;
    }

    // GET /api/creators/summary  화면에 "채널 몇 개, 영상 몇 개를 언제 모았는지" 보여 줄 때 쓴다
    @GetMapping("/creators/summary")
    public Map<String, Object> summary() {
        String collectedAt = runs.findTopByOrderByCollectedAtDesc().map(r -> r.getCollectedAt().toString()).orElse("");
        return Map.of("creators", accounts.countCurrentYoutube(), "videos", contents.countCurrent(), "collectedAt", collectedAt);
    }

    // POST /api/recommend  body: { "category":"skincare", "country":"US", "budget":1500, "goal":"aware" }
    @PostMapping("/recommend")
    public List<Recommendation> recommend(@RequestBody RecommendRequest request) {
        return recommendService.recommend(request);
    }
}

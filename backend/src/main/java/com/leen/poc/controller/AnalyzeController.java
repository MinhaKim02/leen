package com.leen.poc.controller;

import com.leen.poc.dto.AnalyzeRequest;
import com.leen.poc.dto.AnalyzeResponse;
import com.leen.poc.service.AnalyzeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// 컨트롤러: HTTP 요청을 받아서 서비스에 넘기고, 결과를 JSON으로 돌려주는 "창구" 역할만 한다.
@RestController
@RequestMapping("/api")
public class AnalyzeController {

    private final AnalyzeService analyzeService;

    // 생성자 주입: 스프링이 AnalyzeService 객체를 만들어서 넣어준다.
    public AnalyzeController(AnalyzeService analyzeService) {
        this.analyzeService = analyzeService;
    }

    // POST /api/analyze  body: { "text": "..." }
    @PostMapping("/analyze")
    public ResponseEntity<AnalyzeResponse> analyze(@RequestBody AnalyzeRequest request) {
        if (request.text() == null || request.text().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(analyzeService.analyze(request.text()));
    }

    // 서버가 살아 있는지, 어떤 모드인지 확인용: GET /api/health
    @GetMapping("/health")
    public String health() {
        return "ok (mode=" + analyzeService.mode() + ")";
    }
}

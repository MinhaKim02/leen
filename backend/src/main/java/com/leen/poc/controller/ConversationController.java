package com.leen.poc.controller;

import com.leen.poc.service.ConversationService;
import com.leen.poc.service.ConversationService.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

// 3단계 연락과 조건 확인, 4단계 확정 API. 모두 로그인 필요
@RestController
@RequestMapping("/api")
public class ConversationController {

    private final ConversationService service;

    public ConversationController(ConversationService service) {
        this.service = service;
    }

    private static UUID owner(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }

    // GET /api/shortlist/{id}/thread  후보 한 명과의 대화, 합친 조건, 다음 메일 초안, 확정 내용
    @GetMapping("/shortlist/{id}/thread")
    public ThreadView thread(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.thread(owner(jwt), id);
    }

    // PUT /api/shortlist/{id}/offer  { productName?, productUrl?, videoUrl?, amount, currency: USD|JPY }  첫 메일 전에 정하는 제안
    @PutMapping("/shortlist/{id}/offer")
    public ThreadView offer(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody OfferRequest req) {
        service.offer(owner(jwt), id, req);
        return service.thread(owner(jwt), id);
    }

    // POST /api/shortlist/{id}/messages  { direction: OUT|IN, subject?, body }
    @PostMapping("/shortlist/{id}/messages")
    public ThreadView message(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody MessageRequest req) {
        service.addMessage(owner(jwt), id, req);
        return service.thread(owner(jwt), id);
    }

    // POST /api/shortlist/{id}/confirm  { fee, deliverables, postDate?, paymentDate?, usageRights? }
    @PostMapping("/shortlist/{id}/confirm")
    public ThreadView confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody ConfirmRequest req) {
        service.confirm(owner(jwt), id, req);
        return service.thread(owner(jwt), id);
    }

    // PATCH /api/tasks/{id}  { done }
    @PatchMapping("/tasks/{id}")
    public Map<String, Boolean> task(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody Map<String, Boolean> req) {
        boolean done = Boolean.TRUE.equals(req.get("done"));
        service.markTask(owner(jwt), id, done);
        return Map.of("done", done);
    }
}

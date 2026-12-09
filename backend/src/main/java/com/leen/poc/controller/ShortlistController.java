package com.leen.poc.controller;

import com.leen.poc.service.ShortlistExcel;
import com.leen.poc.service.ShortlistService;
import com.leen.poc.service.ShortlistService.*;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// 2단계 후보 검토 API. 모두 로그인 필요 (SecurityConfig), 사용자는 토큰의 sub로 정한다
@RestController
@RequestMapping("/api")
public class ShortlistController {

    private final ShortlistService service;
    private final ShortlistExcel excel;

    public ShortlistController(ShortlistService service, ShortlistExcel excel) {
        this.service = service;
        this.excel = excel;
    }

    private static UUID owner(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }

    // GET /api/shortlist  내 캠페인별 후보 목록
    @GetMapping("/shortlist")
    public List<CampaignView> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(owner(jwt));
    }

    // POST /api/shortlist  { category, country, budget, goal, creatorId }  후보 담기
    @PostMapping("/shortlist")
    public Map<String, Long> add(@AuthenticationPrincipal Jwt jwt, @RequestBody AddRequest req) {
        return Map.of("id", service.add(owner(jwt), req));
    }

    // PATCH /api/shortlist/{id}  { status?, priority?, version }  → 새 version
    @PatchMapping("/shortlist/{id}")
    public Map<String, Long> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody UpdateRequest req) {
        return Map.of("version", service.update(owner(jwt), id, req));
    }

    @DeleteMapping("/shortlist/{id}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.remove(owner(jwt), id);
        return ResponseEntity.noContent().build();
    }

    // POST /api/shortlist/{id}/notes  { body }
    @PostMapping("/shortlist/{id}/notes")
    public NoteView note(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody Map<String, String> req) {
        String email = jwt.getClaimAsString("email");
        return service.addNote(owner(jwt), id, req.get("body"), email == null ? null : email.split("@")[0]);
    }

    // GET /api/campaigns/{id}/export  후보 목록 엑셀 파일
    @GetMapping("/campaigns/{id}/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) throws IOException {
        CampaignView c = service.one(owner(jwt), id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("LEEN 후보 목록 (" + c.title() + ").xlsx", StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .body(excel.write(c));
    }
}

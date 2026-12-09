package com.leen.poc.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MeController {

    // GET /api/me  로그인한 사용자 확인. 토큰의 sub(사용자 ID)가 모든 사용자별 데이터의 owner_id가 된다
    @GetMapping("/api/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        return Map.of("id", jwt.getSubject(), "email", email == null ? "" : email);
    }
}

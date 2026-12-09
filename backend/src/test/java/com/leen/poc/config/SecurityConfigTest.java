package com.leen.poc.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Supabase가 발급하는 것과 같은 모양의 토큰을 직접 만들어서 검증 규칙을 확인한다
@SpringBootTest(properties = {
        "leen.supabase.url=https://test-project.supabase.co",
        "leen.supabase.jwt-secret=" + SecurityConfigTest.SECRET})
@AutoConfigureMockMvc
public class SecurityConfigTest {

    public static final String SECRET = "test-secret-that-is-at-least-32-bytes-long";
    public static final String ISSUER = "https://test-project.supabase.co/auth/v1";

    @Autowired MockMvc mvc;

    static String token(String issuer, String audience, long expiresInSec, String secret) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("11111111-2222-3333-4444-555555555555")
                .issuer(issuer).audience(audience).claim("email", "brand@example.com").claim("role", "authenticated")
                .issueTime(new Date()).expirationTime(new Date(System.currentTimeMillis() + expiresInSec * 1000)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(secret));
        return jwt.serialize();
    }

    @Test
    void 추천과_상태확인은_로그인_없이_쓸_수_있다() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(post("/api/recommend").contentType("application/json")
                .content("{\"category\":\"skincare\",\"country\":\"US\",\"budget\":1500,\"goal\":\"aware\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void 토큰이_없으면_내_정보는_401() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void 올바른_토큰이면_사용자_ID를_돌려준다() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token(ISSUER, "authenticated", 3600, SECRET)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("11111111-2222-3333-4444-555555555555"))
                .andExpect(jsonPath("$.email").value("brand@example.com"));
    }

    @Test
    void 다른_비밀값으로_서명한_토큰은_401() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token(ISSUER, "authenticated", 3600, "another-secret-that-is-at-least-32-bytes!")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 만료된_토큰은_401() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token(ISSUER, "authenticated", -120, SECRET)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 다른_프로젝트가_발급한_토큰은_401() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token("https://other.supabase.co/auth/v1", "authenticated", 3600, SECRET)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 로그인용이_아닌_토큰은_401() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token(ISSUER, "anon", 3600, SECRET)))
                .andExpect(status().isUnauthorized());
    }
}

package com.leen.poc.config;

import com.nimbusds.jose.JWSAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * 로그인은 Supabase Auth가 하고, 이 서버는 요청에 실린 Supabase JWT가 진짜인지만 검사한다 (세션 없음).
 *
 *   공개: 크리에이터 추천, 메일 분석, 데이터 요약, 상태 확인. 로그인 없이 써 볼 수 있어야 해서
 *   로그인 필요: 나머지 /api/** (내 캠페인, 후보 목록, 연락 기록 등 사용자별 데이터)
 *
 * 토큰 검증 키
 *   SUPABASE_URL이 있으면 {SUPABASE_URL}/auth/v1/.well-known/jwks.json 의 공개키(ES256, RS256)로 검증한다 (Supabase 새 서명 키)
 *   SUPABASE_JWT_SECRET이 있으면 그 비밀값(HS256)으로 검증한다 (Supabase 예전 방식)
 *   발급자(iss)가 우리 Supabase 프로젝트인지, 대상(aud)이 authenticated인지도 확인한다
 *   둘 다 없으면 로그인 기능이 꺼진 상태로 켜지고, 로그인 필요 API는 모두 401을 돌려준다
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        http
            .csrf(c -> c.disable())               // 쿠키 세션이 없고 Authorization 헤더만 쓰므로 CSRF 대상이 아니다
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))   // 로컬 H2 콘솔용
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/health", "/api/recommend", "/api/analyze", "/api/creators/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${leen.supabase.url:}") String supabaseUrl,
                          @Value("${leen.supabase.jwt-secret:}") String secret) {
        String base = supabaseUrl.replaceAll("/+$", "");
        JwtDecoder jwks = base.isBlank() ? null : NimbusJwtDecoder.withJwkSetUri(base + "/auth/v1/.well-known/jwks.json")
                .jwsAlgorithm(SignatureAlgorithm.ES256).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        NimbusJwtDecoder hmac = secret.isBlank() ? null : NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build();

        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(),                            // 만료 시간
                audience("authenticated"),
                base.isBlank() ? t -> OAuth2TokenValidatorResult.success() : new JwtIssuerValidator(base + "/auth/v1"));
        if (jwks instanceof NimbusJwtDecoder n) n.setJwtValidator(validator);
        if (hmac != null) hmac.setJwtValidator(validator);

        return token -> {
            if (jwks == null && hmac == null) throw new BadJwtException("로그인 기능이 설정되지 않았어요");
            // 토큰 머리글의 알고리즘을 보고 맞는 검증기를 고른다
            String alg = algorithmOf(token);
            if (JWSAlgorithm.HS256.getName().equals(alg)) {
                if (hmac == null) throw new BadJwtException("HS256 토큰을 검증할 비밀값이 없어요");
                return hmac.decode(token);
            }
            if (jwks == null) throw new BadJwtException("공개키 주소(SUPABASE_URL)가 없어요");
            return jwks.decode(token);
        };
    }

    static OAuth2TokenValidator<Jwt> audience(String expected) {
        return jwt -> jwt.getAudience() != null && jwt.getAudience().contains(expected)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "aud가 " + expected + "가 아니에요", null));
    }

    private static String algorithmOf(String token) {
        try {
            return com.nimbusds.jwt.JWTParser.parse(token).getHeader().getAlgorithm().getName();
        } catch (Exception e) {
            throw new BadJwtException("토큰 형식이 올바르지 않아요");
        }
    }
}

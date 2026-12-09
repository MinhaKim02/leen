package com.leen.poc.youtube;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * YouTube Data API v3를 부르는 얇은 클라이언트.
 * 키는 코드에 적지 않고 환경변수 YOUTUBE_API_KEY로 받는다.
 * 하루 무료 한도는 10,000 단위. search 1번 = 100, 나머지 호출 1번 = 1.
 */
public class YouTubeClient {

    private static final String BASE = "https://www.googleapis.com/youtube/v3/";
    private final HttpClient http = HttpClient.newBuilder()
            .proxy(java.net.ProxySelector.getDefault()).connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper json = new ObjectMapper();
    private final String apiKey;
    private int quotaUsed = 0;

    public YouTubeClient(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("YOUTUBE_API_KEY 환경변수가 비어 있어요.");
        }
        this.apiKey = apiKey;
    }

    public JsonNode get(String endpoint, Map<String, String> params) throws IOException, InterruptedException {
        String query = params.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + endpoint + "?" + query))
                // 키는 URL이 아니라 헤더로 보낸다. 주소가 로그에 찍혀도 키는 남지 않는다
                .header("X-Goog-Api-Key", apiKey)
                .timeout(Duration.ofSeconds(20)).GET().build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        quotaUsed += endpoint.equals("search") ? 100 : 1;
        if (res.statusCode() != 200) {
            throw new IOException("YouTube API " + endpoint + " 실패 (" + res.statusCode() + "): " + res.body());
        }
        return json.readTree(res.body());
    }

    public int quotaUsed() { return quotaUsed; }
}

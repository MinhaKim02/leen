package com.leen.poc.youtube;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;

/**
 * 수집을 한 번 돌려 스냅숏 파일을 만드는 실행용 클래스. 서버와 따로 돈다.
 * 매주 GitHub Actions(.github/workflows/weekly-creator-refresh.yml)가 돌리고, 손으로 돌려도 된다.
 *
 *   YOUTUBE_API_KEY=... ./mvnw -q compile exec:java
 *
 * 기존 스냅숏이 있으면 그 채널들을 새로 받고 모자란 만큼 더한다. --fresh 를 주면 처음부터 모은다.
 * 결과: src/main/resources/youtube-snapshot.json (할당량 약 3,000 단위 사용)
 */
public class CollectSnapshot {
    public static void main(String[] args) throws Exception {
        boolean fresh = java.util.Arrays.asList(args).contains("--fresh");
        File out = new File("src/main/resources/youtube-snapshot.json");
        ObjectMapper json = new ObjectMapper();
        YouTubeCollector collector = new YouTubeCollector(new YouTubeClient(System.getenv("YOUTUBE_API_KEY")));
        Snapshot snap = !fresh && out.exists()
                ? collector.collect(json.readValue(out, Snapshot.class))
                : collector.collect();
        json.enable(SerializationFeature.INDENT_OUTPUT).writeValue(out, snap);
        System.out.println("저장: " + out);
    }
}

package com.leen.poc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.leen.poc.youtube.Snapshot;
import com.leen.poc.youtube.YouTubeClient;
import com.leen.poc.youtube.YouTubeCollector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/**
 * 서버가 켜질 때 유튜브 수집 결과를 DB에 넣는다. 실제로 넣는 일은 SnapshotImporter(트랜잭션 하나)가 한다.
 *
 * 기본: resources/youtube-snapshot.json (미리 모아 둔 결과)을 읽는다. 이미 DB에 같은 결과가 있으면 건너뛴다.
 * LEEN_YOUTUBE_REFRESH=true 이고 YOUTUBE_API_KEY가 있으면 그 자리에서 새로 수집한다. 실패하면 스냅숏으로 돌아간다.
 */
@Component
public class YouTubeSnapshotLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(YouTubeSnapshotLoader.class);

    private final SnapshotImporter importer;
    private final boolean refresh;
    private final String apiKey;

    public YouTubeSnapshotLoader(SnapshotImporter importer,
                                 @Value("${leen.youtube.refresh-on-start:false}") boolean refresh,
                                 @Value("${leen.youtube.api-key:}") String apiKey) {
        this.importer = importer;
        this.refresh = refresh;
        this.apiKey = apiKey;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (refresh && !apiKey.isBlank()) {
            try {
                importer.importSnapshot(new YouTubeCollector(new YouTubeClient(apiKey)).collect(), "API");
                return;
            } catch (Exception e) {
                log.warn("유튜브 실시간 수집 실패, 스냅숏을 씁니다: {}", e.getMessage());
            }
        }
        ClassPathResource res = new ClassPathResource("youtube-snapshot.json");
        if (!res.exists()) {
            log.warn("youtube-snapshot.json이 없어서 크리에이터 데이터가 비어 있어요.");
            return;
        }
        try (InputStream in = res.getInputStream()) {
            importer.importSnapshot(new ObjectMapper().readValue(in, Snapshot.class), "SNAPSHOT");
        }
    }
}

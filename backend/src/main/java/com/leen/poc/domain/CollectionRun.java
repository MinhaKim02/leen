package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;

// 수집을 한 번 돌린 기록. 같은 스냅숏을 두 번 넣지 않으려고 (source, collected_at)이 유일하다
@Entity
@Table(name = "collection_run")
public class CollectionRun {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String source;
    private Instant collectedAt;
    private int quotaUsed;
    private int channelCount;
    private int contentCount;
    private Instant createdAt = Instant.now();

    protected CollectionRun() {}

    public CollectionRun(String source, Instant collectedAt) {
        this.source = source;
        this.collectedAt = collectedAt;
    }

    public void finish(int channels, int contents, int quota) {
        this.channelCount = channels;
        this.contentCount = contents;
        this.quotaUsed = quota;
    }

    public Long getId() { return id; }
    public String getSource() { return source; }
    public Instant getCollectedAt() { return collectedAt; }
    public int getChannelCount() { return channelCount; }
    public int getContentCount() { return contentCount; }
}

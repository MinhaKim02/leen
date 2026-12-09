package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;

// 후보에 남긴 메모 ("단가 다시 물어보기", "팀장님이 좋아함" 등)
@Entity
@Table(name = "note")
public class Note {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shortlist_item_id")
    private ShortlistItem item;

    private String body;
    private String authorName;
    private Instant createdAt = Instant.now();

    protected Note() {}

    public Note(ShortlistItem item, String body, String authorName) {
        this.item = item;
        this.body = body;
        this.authorName = authorName;
    }

    public Long getId() { return id; }
    public ShortlistItem getItem() { return item; }
    public String getBody() { return body; }
    public String getAuthorName() { return authorName; }
    public Instant getCreatedAt() { return createdAt; }
}

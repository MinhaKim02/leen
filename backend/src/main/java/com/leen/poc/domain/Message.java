package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;

// 후보와 주고받은 메일 한 통. OUT은 브랜드가 보낸 것, IN은 크리에이터가 보낸 답장
@Entity
@Table(name = "message")
public class Message {

    public enum Direction { OUT, IN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shortlist_item_id")
    private ShortlistItem item;

    @Enumerated(EnumType.STRING)
    private Direction direction;
    private String language;
    private String subject;
    private String body;
    private Instant sentAt = Instant.now();

    protected Message() {}

    public Message(ShortlistItem item, Direction direction, String language, String subject, String body) {
        this.item = item;
        this.direction = direction;
        this.language = language;
        this.subject = subject;
        this.body = body;
    }

    public Long getId() { return id; }
    public ShortlistItem getItem() { return item; }
    public Direction getDirection() { return direction; }
    public String getLanguage() { return language; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public Instant getSentAt() { return sentAt; }
}

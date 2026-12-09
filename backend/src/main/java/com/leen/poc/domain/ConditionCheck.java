package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// 메일 한 통을 12가지 조건으로 나눠 본 결과. 메일 하나에 한 번만 (message_id 유일)
@Entity
@Table(name = "condition_check")
public class ConditionCheck {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "message_id")
    private Message message;

    private String mode;
    private int confirmedCount;
    private int unclearCount;
    private int missingCount;
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "check", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ConditionRow> rows = new ArrayList<>();

    protected ConditionCheck() {}

    public ConditionCheck(Message message, String mode) {
        this.message = message;
        this.mode = mode;
    }

    public void add(String field, String status, String quote) {
        rows.add(new ConditionRow(this, field, status, quote));
        switch (status) {
            case "확정", "불가" -> confirmedCount++;   // 정해진 조건: 동의함, 하지 않기로 함
            case "불명확", "제안됨" -> unclearCount++;
            default -> missingCount++;
        }
    }

    public Long getId() { return id; }
    public Message getMessage() { return message; }
    public String getMode() { return mode; }
    public int getConfirmedCount() { return confirmedCount; }
    public int getUnclearCount() { return unclearCount; }
    public int getMissingCount() { return missingCount; }
    public List<ConditionRow> getRows() { return rows; }
}

package com.leen.poc.domain;

import jakarta.persistence.*;

// 조건표 한 줄 (condition_item 테이블). status는 확정(동의함), 불가, 제안됨, 불명확, 빠짐(미언급)
@Entity
@Table(name = "condition_item")
public class ConditionRow {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "check_id")
    private ConditionCheck check;

    private String field;
    private String status;
    private String quote;

    protected ConditionRow() {}

    ConditionRow(ConditionCheck check, String field, String status, String quote) {
        this.check = check;
        this.field = field;
        this.status = status;
        this.quote = quote == null || quote.isBlank() ? null : (quote.length() > 1000 ? quote.substring(0, 1000) : quote);
    }

    public String getField() { return field; }
    public String getStatus() { return status; }
    public String getQuote() { return quote; }
    public ConditionCheck getCheck() { return check; }
}

package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

// 확정 뒤에 할 일 (샘플 보내기, 게시 확인, 정산 등)
@Entity
@Table(name = "task")
public class Task {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agreement_id")
    private Agreement agreement;

    private String title;
    private LocalDate dueDate;
    private int sortOrder;
    private boolean done;
    private Instant doneAt;

    protected Task() {}

    Task(Agreement agreement, String title, LocalDate dueDate, int sortOrder) {
        this.agreement = agreement;
        this.title = title;
        this.dueDate = dueDate;
        this.sortOrder = sortOrder;
    }

    public void mark(boolean done) {
        this.done = done;
        this.doneAt = done ? Instant.now() : null;
    }

    public Long getId() { return id; }
    public Agreement getAgreement() { return agreement; }
    public String getTitle() { return title; }
    public LocalDate getDueDate() { return dueDate; }
    public int getSortOrder() { return sortOrder; }
    public boolean isDone() { return done; }
}

package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// 4단계 확정: 합의한 조건과 그 뒤에 할 일. 후보 하나에 하나만
@Entity
@Table(name = "agreement")
public class Agreement {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shortlist_item_id")
    private ShortlistItem item;

    private String fee;
    private String deliverables;
    private LocalDate postDate;
    private LocalDate paymentDate;
    private String usageRights;
    private String terms;               // JSON: 확정할 때의 12가지 조건 전체
    private Instant confirmedAt = Instant.now();

    @OneToMany(mappedBy = "agreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder")
    private List<Task> tasks = new ArrayList<>();

    protected Agreement() {}

    public Agreement(ShortlistItem item, String fee, String deliverables, LocalDate postDate, LocalDate paymentDate,
                     String usageRights, String terms) {
        this.item = item;
        this.fee = fee;
        this.deliverables = deliverables;
        this.postDate = postDate;
        this.paymentDate = paymentDate;
        this.usageRights = usageRights;
        this.terms = terms;
    }

    public void addTask(String title, LocalDate due) {
        tasks.add(new Task(this, title, due, tasks.size()));
    }

    public Long getId() { return id; }
    public ShortlistItem getItem() { return item; }
    public String getFee() { return fee; }
    public String getDeliverables() { return deliverables; }
    public LocalDate getPostDate() { return postDate; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getUsageRights() { return usageRights; }
    public String getTerms() { return terms; }
    public Instant getConfirmedAt() { return confirmedAt; }
    public List<Task> getTasks() { return tasks; }
}

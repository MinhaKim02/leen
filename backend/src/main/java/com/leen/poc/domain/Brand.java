package com.leen.poc.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "brand")
public class Brand {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private boolean isKbeauty = true;

    protected Brand() {}
    public Brand(String name) { this.name = name; }

    public Long getId() { return id; }
    public String getName() { return name; }
}

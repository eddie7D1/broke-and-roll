package com.example.server.entity;

import jakarta.persistence.*;

@Entity
public class Scenario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false, length=120)
    private String name;

    @Column(length=2000)
    private String description;

    @Column(nullable=false)
    private long initialBalance;

    public Scenario() { }

    public Scenario(String name, String description, long initialBalance) {
        this.name = name;
        this.description = description;
        this.initialBalance = initialBalance;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public long getInitialBalance() { return initialBalance; }

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setInitialBalance(long initialBalance) { this.initialBalance = initialBalance; }
}

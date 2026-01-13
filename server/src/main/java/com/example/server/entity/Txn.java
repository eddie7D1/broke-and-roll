package com.example.server.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "transactions")
public class Txn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false)
    private GameSession session;

    @ManyToOne(optional=false)
    private Category category;

    @Column(nullable=false)
    private long amount; // magnitude (sign implied by category type)

    @Column(nullable=false)
    private Instant time;

    @Column(length=1000)
    private String description;

    public Txn() { }

    public Txn(GameSession session, Category category, long amount, String description) {
        this.session = session;
        this.category = category;
        this.amount = amount;
        this.description = description;
        this.time = Instant.now();
    }

    public Long getId() { return id; }
    public GameSession getSession() { return session; }
    public Category getCategory() { return category; }
    public long getAmount() { return amount; }
    public Instant getTime() { return time; }
    public String getDescription() { return description; }

    public void setId(Long id) { this.id = id; }
    public void setSession(GameSession session) { this.session = session; }
    public void setCategory(Category category) { this.category = category; }
    public void setAmount(long amount) { this.amount = amount; }
    public void setTime(Instant time) { this.time = time; }
    public void setDescription(String description) { this.description = description; }
}

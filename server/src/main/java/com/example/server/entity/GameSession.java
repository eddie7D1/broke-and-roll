package com.example.server.entity;

import com.example.server.entity.enums.RiskLevel;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false)
    private User user;

    @ManyToOne(optional=false)
    private Scenario scenario;

    @Column(nullable=false)
    private Instant startTime;

    private Instant endTime;

    @Column(nullable=false)
    private long currentBalance;

    private long finalBalance;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=10)
    private RiskLevel riskLevel = RiskLevel.LOW;

    @Column(nullable=false)
    private int turnIndex = 0;

    public GameSession() { }

    public GameSession(User user, Scenario scenario) {
        this.user = user;
        this.scenario = scenario;
        this.startTime = Instant.now();
        this.currentBalance = scenario.getInitialBalance();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Scenario getScenario() { return scenario; }
    public Instant getStartTime() { return startTime; }
    public Instant getEndTime() { return endTime; }
    public long getCurrentBalance() { return currentBalance; }
    public long getFinalBalance() { return finalBalance; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public int getTurnIndex() { return turnIndex; }

    public void setId(Long id) { this.id = id; }
    public void setUser(User user) { this.user = user; }
    public void setScenario(Scenario scenario) { this.scenario = scenario; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }
    public void setCurrentBalance(long currentBalance) { this.currentBalance = currentBalance; }
    public void setFinalBalance(long finalBalance) { this.finalBalance = finalBalance; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
    public void setTurnIndex(int turnIndex) { this.turnIndex = turnIndex; }
}

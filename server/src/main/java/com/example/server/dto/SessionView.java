package com.example.server.dto;

import com.example.server.entity.enums.RiskLevel;

import java.time.Instant;

public record SessionView(
        Long id,
        UserView user,
        ScenarioView scenario,
        long currentBalance,
        int turnIndex,
        RiskLevel riskLevel,
        Instant startTime,
        Instant endTime
) {}

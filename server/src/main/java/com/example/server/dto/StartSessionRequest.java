package com.example.server.dto;

import jakarta.validation.constraints.NotNull;

public record StartSessionRequest(@NotNull Long scenarioId) {}

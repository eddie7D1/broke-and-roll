package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ChooseTurnRequest(
        @NotNull Long sessionId,
        @NotBlank String actionCode
) {}

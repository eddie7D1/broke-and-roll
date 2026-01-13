package com.example.server.dto;

import java.time.Instant;

public record TxnView(
        Long id,
        Long sessionId,
        String categoryName,
        long amount,
        String description,
        Instant time
) {}

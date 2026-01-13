package com.example.server.dto;

import com.example.server.entity.enums.PersonaType;

public record ReportView(
        Long id,
        Long sessionId,
        PersonaType personaType,
        String summaryText
) {}

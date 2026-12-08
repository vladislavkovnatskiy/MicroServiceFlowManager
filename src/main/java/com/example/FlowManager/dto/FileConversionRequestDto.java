package com.example.FlowManager.dto;

import java.util.UUID;

public record FileConversionRequestDto(
        UUID eventId,
        String sourcePath
) {}

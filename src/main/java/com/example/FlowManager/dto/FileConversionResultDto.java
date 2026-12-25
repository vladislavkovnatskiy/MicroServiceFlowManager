package com.example.FlowManager.dto;

import java.util.UUID;

public record FileConversionResultDto(
        UUID eventId,
        boolean success,
        String sourcePath,
        String pdfPath,
        String errorMessage
) {
}

package com.example.FlowManager.dto;

import java.util.UUID;

public record FileStatusResponse(
        UUID fileId,
        String status,
        String originalFilename,
        String resultPath,
        String errorMessage
) {
}

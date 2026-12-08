package com.example.FlowManager.dto;

import java.util.UUID;

public record FileUploadResponse(
        UUID fileId,
        String status,
        String OriginalFileName
) {}

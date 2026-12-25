package com.example.FlowManager.dto;

import com.example.FlowManager.entity.FileTask;

public record DownloadResult(FileTask task, byte[] pdf) {
}

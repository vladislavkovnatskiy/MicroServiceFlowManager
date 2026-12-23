package com.example.FlowManager.controller;

import com.example.FlowManager.dto.DownloadResult;
import com.example.FlowManager.dto.FileStatusResponse;
import com.example.FlowManager.dto.FileUploadResponse;
import com.example.FlowManager.entity.FileTask;
import com.example.FlowManager.service.FileTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileTaskService fileTaskService;

    @PostMapping
    public ResponseEntity<FileUploadResponse> upload(
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(fileTaskService.upload(file));
    }

    @GetMapping("/{fileId}/status")
    public ResponseEntity<FileStatusResponse> getStatus(@PathVariable UUID fileId) {
        FileTask task = fileTaskService.getTask(fileId);

        return ResponseEntity.ok(new FileStatusResponse(
                task.getId(),
                task.getStatus().name(),
                task.getOriginalFilename(),
                task.getResultPath(),
                task.getErrorMessage()
        ));
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> download(@PathVariable UUID fileId) {
        DownloadResult result = fileTaskService.download(fileId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + result.task().getOriginalFilename() + ".pdf\"")
                .body(result.pdf());
    }
}

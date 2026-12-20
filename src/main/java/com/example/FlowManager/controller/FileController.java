package com.example.FlowManager.controller;

import com.example.FlowManager.dto.FileStatusResponse;
import com.example.FlowManager.dto.FileUploadResponse;
import com.example.FlowManager.entity.FileTask;
import com.example.FlowManager.service.FileTaskService;
import com.example.FlowManager.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final StorageService storageService;
    private final FileTaskService fileTaskService;

    @PostMapping
    public ResponseEntity<FileUploadResponse> upload(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        // Сохраняем файл в SeaweedFS
        String sourcePath = "input/" + System.currentTimeMillis() + "_" + originalFilename;
        storageService.write(sourcePath, file.getBytes(), file.getContentType());

        // Создаём задачу + Outbox_событие в одной транзакции
        FileTask task = fileTaskService.createTaskAndOutbox(originalFilename, sourcePath);

        log.info("File uploaded: fileId={}, sourcePath={}", task.getId(), sourcePath);

        return ResponseEntity.ok(new FileUploadResponse(
                task.getId(),
                task.getStatus().name(),
                originalFilename
        ));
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
        FileTask task = fileTaskService.getTask(fileId);

        if (task.getStatus() != FileTask.FileTaskStatus.SUCCESS) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        byte[] pdf = storageService.read(task.getResultPath());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + task.getOriginalFilename() + ".pdf\"")
                .body(pdf);
    }
}

package com.example.FlowManager.controller;

import com.example.FlowManager.dto.FileConversionRequestDto;
import com.example.FlowManager.dto.FileUploadResponse;
import com.example.FlowManager.entity.FileTask;
import com.example.FlowManager.repository.FileTaskRepository;
import com.example.FlowManager.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileTaskRepository fileTaskRepository;
    private final StorageService storageService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.request-topic}")
    private String requestTopic;

    @PostMapping
    public ResponseEntity<FileUploadResponse> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        // Сохраняем файл в SeaweedFS
        String sourcePath = "input/" + System.currentTimeMillis() + "_" + originalFilename;
        storageService.write(sourcePath, file.getBytes(), file.getContentType());

        // Создаём задачу в БД
        FileTask task = FileTask.create(originalFilename, sourcePath);
        fileTaskRepository.save(task);

        // Отправляем событие в Kafka
        FileConversionRequestDto event = new FileConversionRequestDto(task.getEventId(), sourcePath);
        kafkaTemplate.send(requestTopic, event);

        log.info("File uploaded: fileId={}, sourcePath={}", task.getId(), sourcePath);
        return ResponseEntity.ok(new FileUploadResponse(
                task.getId(),
                task.getStatus().name(),
                originalFilename
        ));
    }
}

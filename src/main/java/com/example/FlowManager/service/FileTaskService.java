package com.example.FlowManager.service;

import com.example.FlowManager.dto.DownloadResult;
import com.example.FlowManager.dto.FileConversionRequestDto;
import com.example.FlowManager.dto.FileStatusResponse;
import com.example.FlowManager.dto.FileUploadResponse;
import com.example.FlowManager.entity.FileTask;
import com.example.FlowManager.entity.OutboxEvent;
import com.example.FlowManager.exception.FileNotFoundException;
import com.example.FlowManager.exception.FileNotReadyException;
import com.example.FlowManager.exception.StorageException;
import com.example.FlowManager.repository.FileTaskRepository;
import com.example.FlowManager.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.UUID;


@Slf4j
@Service
@RequiredArgsConstructor
public class FileTaskService {
    private final FileTaskRepository fileTaskRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;
    private final StorageService storageService;

    @Value("${app.kafka.request-topic}")
    private String requestTopic;

    @Transactional
    public FileTask createTaskAndOutbox(String originalFilename, String sourcePath) {
        // Создаём задачу в БД
        FileTask task = FileTask.create(originalFilename, sourcePath);
        fileTaskRepository.save(task);

        // Сериализуем событие и сохраняем в Outbox в ТОЙ ЖЕ транзакции
        FileConversionRequestDto event = new FileConversionRequestDto(task.getEventId(), sourcePath);

        try {
            String payload = jsonMapper.writeValueAsString(event);
            outboxEventRepository.save(new OutboxEvent(task.getEventId(), payload, requestTopic));
        } catch (JacksonException e) {
            throw new IllegalStateException("Cannot serialize conversion request", e);
        }

        return task;
    }

    public FileTask getTask(UUID fileId) {
        return fileTaskRepository.findById(fileId)
                .orElseThrow(() -> new FileNotFoundException("FileTask not found: " + fileId));
    }

    public DownloadResult download(UUID fileId) {
        FileTask task = getTask(fileId);

        if (task.getStatus() != FileTask.FileTaskStatus.SUCCESS) {
            throw new FileNotReadyException("File is not ready for download: status=" + task.getStatus());
        }

        byte[] pdf = storageService.read(task.getResultPath());
        return new DownloadResult(task, pdf);
    }

    @Transactional
    public FileUploadResponse upload(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Original filename is empty");
        }

        String sourcePath = "input/" + System.currentTimeMillis() + "_" + originalFilename;
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new StorageException("Cannot read uploaded file", e);
        }
        storageService.write(sourcePath, bytes, file.getContentType());

        // Создаём задачу + Outbox_событие в одной транзакции
        FileTask task = createTaskAndOutbox(originalFilename, sourcePath);

        log.info("File uploaded: fileId={}, sourcePath={}", task.getId(), sourcePath);

        return new FileUploadResponse(
                task.getId(),
                task.getStatus().name(),
                originalFilename
        );
    }

    public FileStatusResponse getStatus(UUID fileId) {
        FileTask task = getTask(fileId);
        return new FileStatusResponse(
                task.getId(),
                task.getStatus().name(),
                task.getOriginalFilename(),
                task.getResultPath(),
                task.getErrorMessage()
        );
    }
}

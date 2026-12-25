package com.example.FlowManager.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "file_tasks",
        indexes = @Index(name = "idx_file_tasks_event_id",
                columnList = "event_id")
)
@Getter
@Setter
@NoArgsConstructor
public class FileTask {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false, updatable = false, unique = true)
    private UUID eventId;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "source_path", nullable = false)
    private String sourcePath;

    @Column(name = "result_path")
    private String resultPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private FileTaskStatus status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Фабричный метод для создания новой задачи
    public static FileTask create(String originalFilename, String sourcePath) {
        FileTask task = new FileTask();
        task.id = UUID.randomUUID();
        task.eventId = UUID.randomUUID();
        task.setOriginalFilename(originalFilename);
        task.setSourcePath(sourcePath);
        task.status = FileTaskStatus.IN_PROGRESS;
        task.createdAt = Instant.now();
        task.updatedAt = Instant.now();
        return task;
    }

    // Задача успешно сконвертирована
    public void markSuccess(String resultPath) {
        this.status = FileTaskStatus.SUCCESS;
        this.resultPath = resultPath;
        this.errorMessage = null;
        this.updatedAt = Instant.now();
    }

    // Задача ошибочна
    public void markError(String errorMessage) {
        this.status = FileTaskStatus.ERROR;
        this.errorMessage = errorMessage;
        this.updatedAt = Instant.now();
    }

    public enum FileTaskStatus {
        IN_PROGRESS, SUCCESS, ERROR
    }
}

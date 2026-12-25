package com.example.FlowManager.repository;

import com.example.FlowManager.entity.FileTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FileTaskRepository extends JpaRepository<FileTask, UUID> {
    Optional<FileTask> findByEventId(UUID eventId);
}
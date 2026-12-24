package com.example.FlowManager.kafka;

import com.example.FlowManager.dto.FileConversionResultDto;
import com.example.FlowManager.entity.FileTask;
import com.example.FlowManager.exception.FileNotFoundException;
import com.example.FlowManager.repository.FileTaskRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileConversionResultConsumer {

    private final FileTaskRepository fileTaskRepository;

    @KafkaListener(
            topics = "${app.kafka.result-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void onMessage(FileConversionResultDto result) {

        log.info("Received conversion result: eventId={}, success={}", result.eventId(), result.success());

        FileTask task = fileTaskRepository.findByEventId(result.eventId())
        .orElseThrow(() -> new FileNotFoundException(
                "FileTask not found for eventId: " + result.eventId()));
        if (result.success()) {
            task.markSuccess(result.pdfPath());
            log.info("Task {} marked as SUCCESS, resultPath={}", task.getId(), result.pdfPath());
        } else {
            task.markError(result.errorMessage());
            log.info("Task {} marked as ERROR: {}", task.getId(), result.errorMessage());
        }

        fileTaskRepository.save(task);
    }
}

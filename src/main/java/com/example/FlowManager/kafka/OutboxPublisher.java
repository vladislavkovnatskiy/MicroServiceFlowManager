package com.example.FlowManager.kafka;

import com.example.FlowManager.entity.OutboxEvent;
import com.example.FlowManager.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedRate = 3000)
    @SchedulerLock(
            name = "OutboxPublisher_publishPending",
            lockAtMostFor = "PT2M",
            lockAtLeastFor = "PT10S"
    )
    @Transactional
    public void publishPending() {
        List<OutboxEvent> events = outboxEventRepository
                .findTop100ByStatusOrderByIdAsc(OutboxEvent.OutboxStatus.PENDING);
        if (events.isEmpty()) return;

        for (OutboxEvent event : events) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getPayload()).get(5, TimeUnit.SECONDS);
                event.markPublished();
                outboxEventRepository.save(event);
                log.debug("Outbox event {} published to {}", event.getId(), event.getTopic());
            } catch (Exception e) {
                log.error("Failed to publish outbox event {}: {}", event.getId(), event.getTopic(), e);
                // Оставляем PENDING, следующий тик попробует снова
            }
        }
    }
}

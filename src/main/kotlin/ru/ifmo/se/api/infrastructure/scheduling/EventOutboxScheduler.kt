package ru.ifmo.se.api.infrastructure.scheduling

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import ru.ifmo.se.api.infrastructure.outbox.EventOutboxProcessor

@Component
@ConditionalOnProperty(
    name = ["app.event-outbox.enabled"],
    havingValue = "true",
)
class EventOutboxScheduler(
    private val processor: EventOutboxProcessor,
) {
    @Scheduled(fixedDelayString = "\${app.event-outbox.poll-delay-ms}")
    fun pollEventOutbox() {
        processor.processPending()
    }
}

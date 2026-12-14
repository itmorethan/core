package ru.ifmo.se.api.infrastructure.scheduling

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.storage.FileDeletionOutboxService
import ru.ifmo.se.api.infrastructure.storage.FileDeletionOutboxProperties

@Component
@ConditionalOnProperty(
    name = ["app.storage.outbox.enabled"],
    havingValue = "true",
)
class FileDeletionOutboxScheduler(
    private val outboxService: FileDeletionOutboxService,
    private val properties: FileDeletionOutboxProperties,
) {
    @Scheduled(fixedDelayString = "\${app.storage.outbox.delay-ms}")
    fun processFileDeletionOutbox() {
        outboxService.processPendingDeletions(properties.batchSize)
    }
}

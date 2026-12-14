package ru.ifmo.se.api.infrastructure.storage

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.storage.outbox")
data class FileDeletionOutboxProperties(
    val enabled: Boolean,
    val delayMs: Long,
    val batchSize: Int,
)

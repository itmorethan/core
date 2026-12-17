package ru.ifmo.se.api.infrastructure.outbox

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.event-outbox")
data class EventOutboxProperties(
    val enabled: Boolean,
    val channel: String,
    val batchSize: Int,
    val maxRetries: Int,
    val pollDelayMs: Long,
    val listenTimeoutMs: Long,
    val reconnectDelayMs: Long,
)

package ru.ifmo.se.api.infrastructure.notification

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class SseHeartbeatScheduler(
    private val sseEmitterRegistry: SseEmitterRegistry,
) {
    @Scheduled(fixedDelay = HEARTBEAT_DELAY_MS)
    fun sendHeartbeat() = sseEmitterRegistry.sendHeartbeat()

    private companion object {
        private const val HEARTBEAT_DELAY_MS = 25_000L
    }
}

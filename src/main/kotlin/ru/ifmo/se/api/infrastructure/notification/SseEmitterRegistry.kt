package ru.ifmo.se.api.infrastructure.notification

import org.springframework.stereotype.Component
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import ru.ifmo.se.api.domain.person.PersonId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

@Component
class SseEmitterRegistry {
    private val emitters = ConcurrentHashMap<PersonId, CopyOnWriteArraySet<SseEmitter>>()

    fun register(personId: PersonId): SseEmitter =
        SseEmitter(0L).apply {
            emitters.computeIfAbsent(personId) { CopyOnWriteArraySet() }.add(this)
            val cleanup = { remove(personId, this) }
            onCompletion(cleanup)
            onTimeout(cleanup)
            onError { cleanup() }
            sendEvent(personId, this, SseEmitter.event().comment("connected"))
        }

    fun send(
        personId: PersonId,
        eventId: String,
        data: Any,
    ) {
        val event =
            SseEmitter
                .event()
                .id(eventId)
                .name("notification")
                .data(data)
        emitters[personId]?.forEach { sendEvent(personId, it, event) }
    }

    fun sendHeartbeat() {
        val heartbeat = SseEmitter.event().comment("keep-alive")
        emitters.forEach { (personId, set) -> set.forEach { sendEvent(personId, it, heartbeat) } }
    }

    private fun sendEvent(
        personId: PersonId,
        emitter: SseEmitter,
        event: SseEmitter.SseEventBuilder,
    ) {
        runCatching { emitter.send(event) }.onFailure { remove(personId, emitter) }
    }

    private fun remove(
        personId: PersonId,
        emitter: SseEmitter,
    ) {
        emitters.computeIfPresent(personId) { _, set -> set.apply { remove(emitter) }.takeIf { it.isNotEmpty() } }
    }
}

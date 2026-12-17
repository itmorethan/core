package ru.ifmo.se.api.infrastructure.redis.notification

import org.springframework.data.redis.connection.Message
import org.springframework.data.redis.connection.MessageListener
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.infrastructure.notification.SseEmitterRegistry
import tools.jackson.databind.ObjectMapper

@Component
class RedisNotificationSubscriber(
    private val objectMapper: ObjectMapper,
    private val mapper: NotificationPushMessageMapper,
    private val sseEmitterRegistry: SseEmitterRegistry,
) : MessageListener {
    override fun onMessage(
        message: Message,
        pattern: ByteArray?,
    ) {
        runCatching {
            val payload = objectMapper.readValue(message.body, NotificationPushMessage::class.java)
            sseEmitterRegistry.send(
                personId = PersonId(payload.recipientId),
                eventId = payload.id.toString(),
                data = mapper.toEventData(payload),
            )
        }
    }
}

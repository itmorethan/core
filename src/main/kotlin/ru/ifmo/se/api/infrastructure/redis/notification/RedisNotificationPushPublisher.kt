package ru.ifmo.se.api.infrastructure.redis.notification

import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.notification.NotificationPushPublisher
import ru.ifmo.se.api.domain.notification.Notification
import tools.jackson.databind.ObjectMapper

@Component
class RedisNotificationPushPublisher(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
    private val mapper: NotificationPushMessageMapper,
    private val properties: NotificationRedisProperties,
) : NotificationPushPublisher {
    override fun publish(notification: Notification) {
        val json = objectMapper.writeValueAsString(mapper.toPushMessage(notification))
        redisTemplate.convertAndSend(properties.redisChannel, json)
    }
}

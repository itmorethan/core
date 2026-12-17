package ru.ifmo.se.api.infrastructure.redis.notification

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.notifications")
data class NotificationRedisProperties(
    val redisChannel: String,
)

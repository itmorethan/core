package ru.ifmo.se.api.infrastructure.redis.notification

import ru.ifmo.se.api.domain.notification.NotificationType
import java.time.Instant
import java.util.UUID

data class NotificationPushMessage(
    val id: UUID,
    val recipientId: UUID,
    val type: NotificationType,
    val title: String,
    val message: String,
    val link: String,
    val isRead: Boolean,
    val createdAt: Instant,
)

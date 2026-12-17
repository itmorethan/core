package ru.ifmo.se.api.presentation.notification

import ru.ifmo.se.api.domain.notification.NotificationType
import java.time.Instant
import java.util.UUID

data class NotificationResponse(
    val id: UUID,
    val type: NotificationType,
    val title: String,
    val message: String,
    val link: String,
    val isRead: Boolean,
    val createdAt: Instant,
)

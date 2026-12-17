package ru.ifmo.se.api.domain.notification

import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant

data class Notification(
    val id: NotificationId,
    val recipientId: PersonId,
    val type: NotificationType,
    val title: String,
    val message: String,
    val link: String,
    val isRead: Boolean = false,
    val createdAt: Instant = Instant.now(),
)

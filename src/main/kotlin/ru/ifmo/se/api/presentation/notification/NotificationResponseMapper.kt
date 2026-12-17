package ru.ifmo.se.api.presentation.notification

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.notification.Notification

@Component
class NotificationResponseMapper {
    fun toResponse(notification: Notification): NotificationResponse =
        NotificationResponse(
            id = notification.id.value,
            type = notification.type,
            title = notification.title,
            message = notification.message,
            link = notification.link,
            isRead = notification.isRead,
            createdAt = notification.createdAt,
        )
}

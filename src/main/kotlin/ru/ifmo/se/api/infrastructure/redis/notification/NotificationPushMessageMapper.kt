package ru.ifmo.se.api.infrastructure.redis.notification

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.notification.Notification

@Component
class NotificationPushMessageMapper {
    fun toPushMessage(notification: Notification): NotificationPushMessage =
        NotificationPushMessage(
            id = notification.id.value,
            recipientId = notification.recipientId.value,
            type = notification.type,
            title = notification.title,
            message = notification.message,
            link = notification.link,
            isRead = notification.isRead,
            createdAt = notification.createdAt,
        )

    fun toEventData(message: NotificationPushMessage): NotificationEventData =
        NotificationEventData(
            id = message.id,
            type = message.type,
            title = message.title,
            message = message.message,
            link = message.link,
            isRead = message.isRead,
            createdAt = message.createdAt,
        )
}

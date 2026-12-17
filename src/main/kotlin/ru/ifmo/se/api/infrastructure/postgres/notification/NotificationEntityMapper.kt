package ru.ifmo.se.api.infrastructure.postgres.notification

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.notification.Notification
import ru.ifmo.se.api.domain.notification.NotificationId
import ru.ifmo.se.api.domain.person.PersonId

@Component
class NotificationEntityMapper {
    fun toDomain(entity: NotificationEntity): Notification =
        Notification(
            id = NotificationId(entity.id),
            recipientId = PersonId(entity.recipientId),
            type = entity.type,
            title = entity.title,
            message = entity.message,
            link = entity.link,
            isRead = entity.isRead,
            createdAt = entity.createdAt,
        )

    fun toEntity(domain: Notification): NotificationEntity =
        NotificationEntity(
            id = domain.id.value,
            recipientId = domain.recipientId.value,
            type = domain.type,
            title = domain.title,
            message = domain.message,
            link = domain.link,
            isRead = domain.isRead,
            createdAt = domain.createdAt,
        )
}

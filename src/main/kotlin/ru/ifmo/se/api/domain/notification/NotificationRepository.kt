package ru.ifmo.se.api.domain.notification

import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.person.PersonId

interface NotificationRepository {
    fun saveAll(notifications: Iterable<Notification>): List<Notification>

    fun findByRecipientId(
        recipientId: PersonId,
        pageQuery: PageQuery,
    ): PageResult<Notification>

    fun countUnread(recipientId: PersonId): Long

    fun markAsRead(
        id: NotificationId,
        recipientId: PersonId,
    ): Boolean

    fun markAllAsRead(recipientId: PersonId): Int
}

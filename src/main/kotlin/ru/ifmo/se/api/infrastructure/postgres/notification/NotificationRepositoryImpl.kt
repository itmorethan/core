package ru.ifmo.se.api.infrastructure.postgres.notification

import org.springframework.stereotype.Repository
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.notification.Notification
import ru.ifmo.se.api.domain.notification.NotificationId
import ru.ifmo.se.api.domain.notification.NotificationRepository
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.infrastructure.postgres.common.toPageRequest
import ru.ifmo.se.api.infrastructure.postgres.common.toPageResult

@Repository
class NotificationRepositoryImpl(
    private val repo: JpaNotificationRepository,
    private val mapper: NotificationEntityMapper,
) : NotificationRepository {
    override fun saveAll(notifications: Iterable<Notification>): List<Notification> {
        val entities = notifications.map(mapper::toEntity)
        return if (entities.isEmpty()) emptyList() else repo.saveAll(entities).map(mapper::toDomain)
    }

    override fun findByRecipientId(
        recipientId: PersonId,
        pageQuery: PageQuery,
    ): PageResult<Notification> {
        val pageable =
            pageQuery.toPageRequest {
                when (it) {
                    "createdAt" -> "createdAt"
                    else -> "id"
                }
            }
        return repo.findAllByRecipientId(recipientId.value, pageable).toPageResult(mapper::toDomain)
    }

    override fun countUnread(recipientId: PersonId): Long = repo.countByRecipientIdAndIsReadFalse(recipientId.value)

    override fun markAsRead(
        id: NotificationId,
        recipientId: PersonId,
    ): Boolean = repo.markAsRead(id.value, recipientId.value) > 0

    override fun markAllAsRead(recipientId: PersonId): Int = repo.markAllAsRead(recipientId.value)
}

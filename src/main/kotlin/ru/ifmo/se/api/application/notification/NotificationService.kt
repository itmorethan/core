package ru.ifmo.se.api.application.notification

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.notification.Notification
import ru.ifmo.se.api.domain.notification.NotificationId
import ru.ifmo.se.api.domain.notification.NotificationNotFoundException
import ru.ifmo.se.api.domain.notification.NotificationRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class NotificationService(
    private val notificationRepository: NotificationRepository,
) {
    @ReadOnlyDataAccess
    fun getNotifications(
        caller: Person,
        pageQuery: PageQuery,
    ): PageResult<Notification> = notificationRepository.findByRecipientId(caller.id, pageQuery)

    @ReadOnlyDataAccess
    fun countUnread(caller: Person): Long = notificationRepository.countUnread(caller.id)

    @WriteDataAccess
    @Transactional
    fun markAsRead(
        caller: Person,
        notificationId: NotificationId,
    ) {
        if (!notificationRepository.markAsRead(notificationId, caller.id)) {
            throw NotificationNotFoundException()
        }
    }

    @WriteDataAccess
    @Transactional
    fun markAllAsRead(caller: Person) {
        notificationRepository.markAllAsRead(caller.id)
    }
}

package ru.ifmo.se.api.application.notification

import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import ru.ifmo.se.api.domain.notification.Notification
import ru.ifmo.se.api.domain.notification.NotificationId
import ru.ifmo.se.api.domain.notification.NotificationRepository
import ru.ifmo.se.api.domain.notification.NotificationType
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant

data class NotificationDraft(
    val recipient: Person,
    val type: NotificationType,
    val title: String,
    val message: String,
    val link: String,
    val actorId: PersonId?,
    val createdAt: Instant,
)

@Service
class NotificationDeliveryService(
    private val notificationRepository: NotificationRepository,
    private val notificationPolicy: NotificationPolicy,
    private val pushPublisher: NotificationPushPublisher,
) {
    fun deliver(drafts: Iterable<NotificationDraft>) {
        val eligible = drafts.filter { notificationPolicy.canReceive(it.recipient.role, it.type) }
        if (eligible.isEmpty()) return

        val notifications =
            eligible.map { draft ->
                val isSelfNotification = draft.actorId != null && draft.recipient.id == draft.actorId
                Notification(
                    id = NotificationId.generate(),
                    recipientId = draft.recipient.id,
                    type = draft.type,
                    title = draft.title,
                    message = draft.message,
                    link = draft.link,
                    isRead = isSelfNotification,
                    createdAt = draft.createdAt,
                )
            }

        val saved = notificationRepository.saveAll(notifications)
        val toPush = saved.filter { !it.isRead }
        pushAfterCommit(toPush)
    }

    private fun pushAfterCommit(notifications: List<Notification>) {
        if (notifications.isEmpty()) return

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() = notifications.forEach(pushPublisher::publish)
                },
            )
        } else {
            notifications.forEach(pushPublisher::publish)
        }
    }
}

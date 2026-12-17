package ru.ifmo.se.api.infrastructure.postgres.notification

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import ru.ifmo.se.api.domain.notification.NotificationType
import ru.ifmo.se.api.infrastructure.postgres.common.BasicEntity
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "notification")
class NotificationEntity(
    @Id
    @Column(name = "notification_id")
    override var id: UUID,
    @Column(name = "recipient_id")
    var recipientId: UUID,
    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    var type: NotificationType,
    @Column(name = "title")
    var title: String,
    @Column(name = "message")
    var message: String,
    @Column(name = "link")
    var link: String,
    @Column(name = "is_read")
    var isRead: Boolean,
    @Column(name = "created_at")
    var createdAt: Instant,
) : BasicEntity()

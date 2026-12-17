package ru.ifmo.se.api.infrastructure.postgres.notification

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface JpaNotificationRepository : JpaRepository<NotificationEntity, UUID> {
    fun findAllByRecipientId(
        recipientId: UUID,
        pageable: Pageable,
    ): Page<NotificationEntity>

    fun countByRecipientIdAndIsReadFalse(recipientId: UUID): Long

    @Modifying
    @Query(
        """
        UPDATE NotificationEntity n
        SET n.isRead = true
        WHERE n.id = :id AND n.recipientId = :recipientId
        """,
    )
    fun markAsRead(
        @Param("id") id: UUID,
        @Param("recipientId") recipientId: UUID,
    ): Int

    @Modifying
    @Query(
        """
        UPDATE NotificationEntity n
        SET n.isRead = true
        WHERE n.recipientId = :recipientId AND n.isRead = false
        """,
    )
    fun markAllAsRead(
        @Param("recipientId") recipientId: UUID,
    ): Int
}

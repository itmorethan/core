package ru.ifmo.se.api.infrastructure.outbox

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface JpaEventOutboxRepository : JpaRepository<EventOutboxEntity, UUID> {
    @Query(
        value = """
        SELECT *
        FROM domain_event_outbox
        WHERE retry_count < :maxRetries
        ORDER BY occurred_at, event_id
        FOR UPDATE SKIP LOCKED
        LIMIT :limit
        """,
        nativeQuery = true,
    )
    fun findBatchForUpdateSkipLocked(
        @Param("maxRetries") maxRetries: Int,
        @Param("limit") limit: Int,
    ): List<EventOutboxEntity>
}

package ru.ifmo.se.api.infrastructure.postgres.storage

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface JpaFileDeletionOutboxRepository : JpaRepository<FileDeletionOutboxEntity, UUID> {
    @Query(
        value = """
        SELECT *
        FROM file_deletion_outbox
        ORDER BY created_at, outbox_id
        FOR UPDATE SKIP LOCKED
        LIMIT :limit
        """,
        nativeQuery = true,
    )
    fun findBatchForUpdateSkipLocked(
        @Param("limit") limit: Int,
    ): List<FileDeletionOutboxEntity>
}

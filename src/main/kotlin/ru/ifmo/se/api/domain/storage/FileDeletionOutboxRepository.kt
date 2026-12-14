package ru.ifmo.se.api.domain.storage

interface FileDeletionOutboxRepository {
    fun enqueue(s3key: String)

    fun enqueueAll(s3keys: Collection<String>)

    fun findBatchForUpdateSkipLocked(limit: Int): List<FileDeletionOutboxEntry>

    fun deleteAllByIds(ids: Collection<FileDeletionOutboxId>)
}

package ru.ifmo.se.api.infrastructure.postgres.storage

import org.springframework.stereotype.Repository
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxEntry
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxId
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxRepository
import java.time.Instant

@Repository
class FileDeletionOutboxRepositoryImpl(
    private val repo: JpaFileDeletionOutboxRepository,
    private val mapper: FileDeletionOutboxEntityMapper,
) : FileDeletionOutboxRepository {
    override fun enqueue(s3key: String) = enqueueAll(listOf(s3key))

    override fun enqueueAll(s3keys: Collection<String>) {
        val now = Instant.now()
        val entities =
            s3keys
                .filter { it.isNotBlank() }
                .distinct()
                .map { key ->
                    FileDeletionOutboxEntity(
                        id = uuidV7(),
                        s3key = key,
                        createdAt = now,
                    )
                }
        if (entities.isNotEmpty()) {
            repo.saveAll(entities)
        }
    }

    override fun findBatchForUpdateSkipLocked(limit: Int): List<FileDeletionOutboxEntry> =
        repo.findBatchForUpdateSkipLocked(limit).map(mapper::toDomain)

    override fun deleteAllByIds(ids: Collection<FileDeletionOutboxId>) {
        if (ids.isNotEmpty()) {
            repo.deleteAllByIdInBatch(ids.map { it.value })
        }
    }
}

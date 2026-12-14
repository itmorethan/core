package ru.ifmo.se.api.infrastructure.postgres.storage

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxEntry
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxId

@Component
class FileDeletionOutboxEntityMapper {
    fun toDomain(entity: FileDeletionOutboxEntity): FileDeletionOutboxEntry =
        FileDeletionOutboxEntry(
            id = FileDeletionOutboxId(entity.id),
            s3key = entity.s3key,
            createdAt = entity.createdAt,
        )

    fun toEntity(domain: FileDeletionOutboxEntry): FileDeletionOutboxEntity =
        FileDeletionOutboxEntity(
            id = domain.id.value,
            s3key = domain.s3key,
            createdAt = domain.createdAt,
        )
}

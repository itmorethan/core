package ru.ifmo.se.api.domain.storage

import java.time.Instant

data class FileDeletionOutboxEntry(
    val id: FileDeletionOutboxId,
    val s3key: String,
    val createdAt: Instant,
)

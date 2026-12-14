package ru.ifmo.se.api.infrastructure.postgres.storage

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import ru.ifmo.se.api.infrastructure.postgres.common.BasicEntity
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "file_deletion_outbox")
class FileDeletionOutboxEntity(
    @Id
    @Column(name = "outbox_id")
    override var id: UUID,
    @Column(name = "s3key")
    var s3key: String,
    @Column(name = "created_at")
    var createdAt: Instant,
) : BasicEntity()

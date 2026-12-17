package ru.ifmo.se.api.infrastructure.outbox

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import ru.ifmo.se.api.infrastructure.postgres.common.BasicEntity
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "domain_event_outbox")
class EventOutboxEntity(
    @Id
    @Column(name = "event_id")
    override var id: UUID,
    @Column(name = "event_type")
    var eventType: String,
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb")
    var payload: String,
    @Column(name = "occurred_at")
    var occurredAt: Instant,
    @Column(name = "retry_count")
    var retryCount: Short = 0,
) : BasicEntity()

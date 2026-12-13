package ru.ifmo.se.api.infrastructure.postgres.contest

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import ru.ifmo.se.api.infrastructure.postgres.common.BasicEntity
import ru.ifmo.se.api.infrastructure.postgres.person.PersonEntity
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "contest_attempt")
class ContestAttemptEntity(
    @Id
    @Column(name = "contest_attempt_id")
    override var id: UUID,
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contest_id")
    var contest: ContestEntity,
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "person_id")
    var person: PersonEntity,
    @Column(name = "attempt_number")
    var attemptNumber: Short,
    @Column(name = "started_at")
    var startedAt: Instant,
    @Column(name = "expires_at")
    var expiresAt: Instant,
    @Column(name = "finished_at")
    var finishedAt: Instant?,
) : BasicEntity()

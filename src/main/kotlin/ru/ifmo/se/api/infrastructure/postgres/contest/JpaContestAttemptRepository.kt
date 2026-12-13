package ru.ifmo.se.api.infrastructure.postgres.contest

import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

interface JpaContestAttemptRepository : JpaRepository<ContestAttemptEntity, UUID> {
    fun findAllByContestIdAndPersonIdOrderByAttemptNumberAsc(
        contestId: UUID,
        personId: UUID,
    ): List<ContestAttemptEntity>

    fun findAllByContestIdOrderByStartedAtDesc(contestId: UUID): List<ContestAttemptEntity>

    fun findFirstByContestIdAndPersonIdAndFinishedAtIsNullAndExpiresAtAfterOrderByStartedAtDesc(
        contestId: UUID,
        personId: UUID,
        now: Instant,
    ): ContestAttemptEntity?

    fun existsByPersonIdAndContestTasksIdAndFinishedAtIsNullAndExpiresAtAfter(
        personId: UUID,
        taskId: UUID,
        now: Instant,
    ): Boolean

    fun countByContestIdAndPersonId(
        contestId: UUID,
        personId: UUID,
    ): Long
}

package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant

data class ContestAttempt(
    val id: ContestAttemptId,
    val contestId: ContestId,
    val personId: PersonId,
    val attemptNumber: Int,
    val startedAt: Instant,
    val expiresAt: Instant,
    val finishedAt: Instant?,
) {
    fun isActive(now: Instant = Instant.now()): Boolean = finishedAt == null && now.isBefore(expiresAt)
}

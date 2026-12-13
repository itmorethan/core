package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant

interface ContestAttemptRepository {
    fun findById(id: ContestAttemptId): ContestAttempt?

    fun findAllByContestIdAndPersonId(
        contestId: ContestId,
        personId: PersonId,
    ): List<ContestAttempt>

    fun findAllByContestId(contestId: ContestId): List<ContestAttempt>

    fun findActive(
        contestId: ContestId,
        personId: PersonId,
        now: Instant,
    ): ContestAttempt?

    fun countByContestIdAndPersonId(
        contestId: ContestId,
        personId: PersonId,
    ): Int

    fun save(attempt: ContestAttempt): ContestAttempt
}

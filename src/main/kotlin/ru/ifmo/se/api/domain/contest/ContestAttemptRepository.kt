package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.task.TaskId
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

    fun hasActiveAttemptForTask(
        personId: PersonId,
        taskId: TaskId,
        now: Instant,
    ): Boolean

    fun countByContestIdAndPersonId(
        contestId: ContestId,
        personId: PersonId,
    ): Int

    fun save(attempt: ContestAttempt): ContestAttempt
}

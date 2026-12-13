package ru.ifmo.se.api.infrastructure.postgres.contest

import org.springframework.stereotype.Repository
import ru.ifmo.se.api.domain.contest.ContestAttempt
import ru.ifmo.se.api.domain.contest.ContestAttemptId
import ru.ifmo.se.api.domain.contest.ContestAttemptRepository
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.task.TaskId
import java.time.Instant

@Repository
class ContestAttemptRepositoryImpl(
    private val repo: JpaContestAttemptRepository,
    private val mapper: ContestAttemptEntityMapper,
) : ContestAttemptRepository {
    override fun findById(id: ContestAttemptId): ContestAttempt? = repo.findById(id.value).map(mapper::toDomain).orElse(null)

    override fun findAllByContestIdAndPersonId(
        contestId: ContestId,
        personId: PersonId,
    ): List<ContestAttempt> =
        repo
            .findAllByContestIdAndPersonIdOrderByAttemptNumberAsc(contestId.value, personId.value)
            .map(mapper::toDomain)

    override fun findAllByContestId(contestId: ContestId): List<ContestAttempt> =
        repo
            .findAllByContestIdOrderByStartedAtDesc(contestId.value)
            .map(mapper::toDomain)

    override fun findActive(
        contestId: ContestId,
        personId: PersonId,
        now: Instant,
    ): ContestAttempt? =
        repo
            .findFirstByContestIdAndPersonIdAndFinishedAtIsNullAndExpiresAtAfterOrderByStartedAtDesc(
                contestId = contestId.value,
                personId = personId.value,
                now = now,
            )?.let(mapper::toDomain)

    override fun hasActiveAttemptForTask(
        personId: PersonId,
        taskId: TaskId,
        now: Instant,
    ): Boolean =
        repo.existsByPersonIdAndContestTasksIdAndFinishedAtIsNullAndExpiresAtAfter(
            personId = personId.value,
            taskId = taskId.value,
            now = now,
        )

    override fun countByContestIdAndPersonId(
        contestId: ContestId,
        personId: PersonId,
    ): Int = repo.countByContestIdAndPersonId(contestId.value, personId.value).toInt()

    override fun save(attempt: ContestAttempt): ContestAttempt = mapper.toDomain(repo.save(mapper.toEntity(attempt)))
}

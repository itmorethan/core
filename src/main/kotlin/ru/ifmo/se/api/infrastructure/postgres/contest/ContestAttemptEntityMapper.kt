package ru.ifmo.se.api.infrastructure.postgres.contest

import jakarta.persistence.EntityManager
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.ContestAttempt
import ru.ifmo.se.api.domain.contest.ContestAttemptId
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.infrastructure.postgres.person.PersonEntity

@Component
class ContestAttemptEntityMapper(
    private val entityManager: EntityManager,
) {
    fun toDomain(entity: ContestAttemptEntity): ContestAttempt =
        ContestAttempt(
            id = ContestAttemptId(entity.id),
            contestId = ContestId(entity.contest.id),
            personId = PersonId(entity.person.id),
            attemptNumber = entity.attemptNumber.toInt(),
            startedAt = entity.startedAt,
            expiresAt = entity.expiresAt,
            finishedAt = entity.finishedAt,
        )

    fun toEntity(domain: ContestAttempt): ContestAttemptEntity =
        ContestAttemptEntity(
            id = domain.id.value,
            contest = entityManager.getReference(ContestEntity::class.java, domain.contestId.value),
            person = entityManager.getReference(PersonEntity::class.java, domain.personId.value),
            attemptNumber = domain.attemptNumber.toShort(),
            startedAt = domain.startedAt,
            expiresAt = domain.expiresAt,
            finishedAt = domain.finishedAt,
        )
}

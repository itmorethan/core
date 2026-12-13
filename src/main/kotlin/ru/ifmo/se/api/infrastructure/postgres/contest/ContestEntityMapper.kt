package ru.ifmo.se.api.infrastructure.postgres.contest

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.Contest
import ru.ifmo.se.api.domain.contest.ContestId

@Component
class ContestEntityMapper {
    fun toDomain(entity: ContestEntity): Contest =
        Contest(
            id = ContestId(entity.id),
            name = entity.name,
            duration = entity.duration,
            maxAttempts = entity.maxAttempts.toInt(),
        )

    fun toEntity(domain: Contest): ContestEntity =
        ContestEntity(
            id = domain.id.value,
            name = domain.name,
            duration = domain.duration,
            maxAttempts = domain.maxAttempts.toShort(),
        )
}

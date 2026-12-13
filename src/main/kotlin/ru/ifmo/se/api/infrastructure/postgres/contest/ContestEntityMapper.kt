package ru.ifmo.se.api.infrastructure.postgres.contest

import jakarta.persistence.EntityManager
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.Contest
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.infrastructure.postgres.organization.CompanyEntity

@Component
class ContestEntityMapper(
    private val entityManager: EntityManager,
) {
    fun toDomain(entity: ContestEntity): Contest =
        Contest(
            id = ContestId(entity.id),
            companyId = CompanyId(entity.company.id),
            name = entity.name,
            duration = entity.duration,
            maxAttempts = entity.maxAttempts.toInt(),
        )

    fun toEntity(domain: Contest): ContestEntity =
        ContestEntity(
            id = domain.id.value,
            company = entityManager.getReference(CompanyEntity::class.java, domain.companyId.value),
            name = domain.name,
            duration = domain.duration,
            maxAttempts = domain.maxAttempts.toShort(),
        )
}

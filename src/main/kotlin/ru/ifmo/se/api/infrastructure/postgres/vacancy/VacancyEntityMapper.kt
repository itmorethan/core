package ru.ifmo.se.api.infrastructure.postgres.vacancy

import jakarta.persistence.EntityManager
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.organization.TeamId
import ru.ifmo.se.api.domain.person.SkillId
import ru.ifmo.se.api.domain.vacancy.Vacancy
import ru.ifmo.se.api.domain.vacancy.VacancyId
import ru.ifmo.se.api.infrastructure.postgres.organization.TeamEntity

@Component
class VacancyEntityMapper(
    private val entityManager: EntityManager,
) {
    fun toDomain(entity: VacancyEntity): Vacancy =
        Vacancy(
            id = VacancyId(entity.id),
            title = entity.title,
            summary = entity.summary,
            description = entity.description,
            teamId = TeamId(entity.team.id),
            city = entity.city,
            status = entity.status,
            salaryFrom = entity.salaryFrom,
            salaryTo = entity.salaryTo,
            experienceFrom = entity.experienceFrom,
            experienceTo = entity.experienceTo,
            skillIds = entity.skillIds.orEmpty().map { SkillId(it) },
            createdAt = entity.createdAt,
            closedAt = entity.closedAt,
        )

    fun toEntity(domain: Vacancy): VacancyEntity =
        VacancyEntity(
            id = domain.id.value,
            title = domain.title,
            summary = domain.summary,
            description = domain.description,
            team = entityManager.getReference(TeamEntity::class.java, domain.teamId.value),
            city = domain.city,
            status = domain.status,
            salaryFrom = domain.salaryFrom,
            salaryTo = domain.salaryTo,
            experienceFrom = domain.experienceFrom,
            experienceTo = domain.experienceTo,
            skillIds = domain.skillIds.map { it.value },
            createdAt = domain.createdAt,
            closedAt = domain.closedAt,
        )
}

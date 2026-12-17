package ru.ifmo.se.api.infrastructure.postgres.person

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.person.Form
import ru.ifmo.se.api.domain.person.FormId
import ru.ifmo.se.api.domain.person.PersonId

@Component
class FormEntityMapper {
    fun toDomain(entity: FormEntity): Form =
        Form(
            id = FormId(entity.id),
            candidateId = PersonId(entity.candidateId),
            name = entity.name,
            university = entity.university,
            motivation = entity.motivation,
            petProjects = entity.petProjects,
            jobExp = entity.jobExp,
            workFormat = entity.workFormat,
            skillIds = entity.skillIds ?: emptyList(),
            createdAt = entity.createdAt,
            archivedAt = entity.archivedAt,
        )

    fun toEntity(form: Form): FormEntity =
        FormEntity(
            id = form.id.value,
            candidateId = form.candidateId.value,
            name = form.name,
            university = form.university,
            motivation = form.motivation,
            petProjects = form.petProjects,
            jobExp = form.jobExp,
            workFormat = form.workFormat,
            skillIds = form.skillIds,
            createdAt = form.createdAt,
            archivedAt = form.archivedAt,
        )
}

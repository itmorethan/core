package ru.ifmo.se.api.presentation.person

import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.person.FormOverview
import ru.ifmo.se.api.domain.person.Form

@Component
class FormResponseMapper {
    fun toResponse(form: Form): FormResponse =
        FormResponse(
            id = form.id.value,
            name = form.name,
            university = form.university,
            motivation = form.motivation,
            petProjects = form.petProjects,
            jobExp = form.jobExp,
            workFormat = form.workFormat,
            skillIds = form.skillIds,
            createdAt = form.createdAt,
        )

    fun toListItemResponse(overview: FormOverview): FormListItemResponse {
        val form = overview.form
        return FormListItemResponse(
            id = form.id.value,
            name = form.name,
            university = form.university,
            motivation = form.motivation,
            petProjects = form.petProjects,
            jobExp = form.jobExp,
            workFormat = form.workFormat,
            skillIds = form.skillIds,
            createdAt = form.createdAt,
            activeApplicationCount = overview.activeApplicationCount,
            editable = overview.editable,
        )
    }
}

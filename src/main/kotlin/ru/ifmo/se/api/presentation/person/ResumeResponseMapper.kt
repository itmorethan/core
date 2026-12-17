package ru.ifmo.se.api.presentation.person

import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.person.ResumeOverview
import ru.ifmo.se.api.domain.person.Resume

@Component
class ResumeResponseMapper {
    fun toResponse(resume: Resume): ResumeResponse =
        ResumeResponse(
            id = resume.id.value,
            filename = resume.filename,
            createdAt = resume.createdAt,
        )

    fun toListItemResponse(overview: ResumeOverview): ResumeListItemResponse =
        ResumeListItemResponse(
            id = overview.resume.id.value,
            filename = overview.resume.filename,
            createdAt = overview.resume.createdAt,
            activeApplicationCount = overview.activeApplicationCount,
        )
}

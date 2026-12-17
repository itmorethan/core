package ru.ifmo.se.api.domain.person

import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult

interface ResumeRepository {
    fun findActiveByCandidateId(
        candidateId: PersonId,
        pageQuery: PageQuery,
    ): PageResult<Resume>

    fun findById(id: ResumeId): Resume?

    fun save(resume: Resume): Resume

    fun delete(resume: Resume)
}

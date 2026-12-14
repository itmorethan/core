package ru.ifmo.se.api.domain.person

import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult

interface FormRepository {
    fun findAllByCandidateId(
        candidateId: PersonId,
        pageQuery: PageQuery,
    ): PageResult<Form>

    fun findById(id: FormId): Form?

    fun save(form: Form): Form

    fun delete(form: Form)
}

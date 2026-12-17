package ru.ifmo.se.api.infrastructure.postgres.person

import org.springframework.stereotype.Repository
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.person.Form
import ru.ifmo.se.api.domain.person.FormId
import ru.ifmo.se.api.domain.person.FormRepository
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.infrastructure.postgres.common.newestFirst
import ru.ifmo.se.api.infrastructure.postgres.common.toPageResult

@Repository
class FormRepositoryImpl(
    private val repo: JpaFormRepository,
    private val mapper: FormEntityMapper,
) : FormRepository {
    override fun findActiveByCandidateId(
        candidateId: PersonId,
        pageQuery: PageQuery,
    ): PageResult<Form> =
        repo
            .findAllByCandidateIdAndArchivedAtIsNull(candidateId.value, pageQuery.newestFirst())
            .toPageResult(mapper::toDomain)

    override fun findById(id: FormId): Form? = repo.findById(id.value).map(mapper::toDomain).orElse(null)

    override fun save(form: Form): Form = mapper.toDomain(repo.save(mapper.toEntity(form)))

    override fun delete(form: Form) {
        repo.deleteById(form.id.value)
    }
}

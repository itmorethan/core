package ru.ifmo.se.api.infrastructure.postgres.person

import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.person.Resume
import ru.ifmo.se.api.domain.person.ResumeId
import ru.ifmo.se.api.domain.person.ResumeRepository
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxRepository
import ru.ifmo.se.api.infrastructure.postgres.common.newestFirst
import ru.ifmo.se.api.infrastructure.postgres.common.toPageResult

@Repository
class ResumeRepositoryImpl(
    private val repo: JpaResumeRepository,
    private val mapper: ResumeEntityMapper,
    private val outboxRepository: FileDeletionOutboxRepository,
) : ResumeRepository {
    override fun findActiveByCandidateId(
        candidateId: PersonId,
        pageQuery: PageQuery,
    ): PageResult<Resume> =
        repo
            .findAllByCandidateIdAndArchivedAtIsNull(candidateId.value, pageQuery.newestFirst())
            .toPageResult(mapper::toDomain)

    override fun findById(id: ResumeId): Resume? = repo.findById(id.value).map(mapper::toDomain).orElse(null)

    @Transactional
    override fun save(resume: Resume): Resume {
        val oldKey = repo.findById(resume.id.value).map { it.s3key }.orElse(null)
        val saved = mapper.toDomain(repo.save(mapper.toEntity(resume)))
        if (oldKey != null && oldKey != resume.s3key) {
            outboxRepository.enqueue(oldKey)
        }
        return saved
    }

    @Transactional
    override fun delete(resume: Resume) {
        repo.deleteById(resume.id.value)
        outboxRepository.enqueue(resume.s3key)
    }
}

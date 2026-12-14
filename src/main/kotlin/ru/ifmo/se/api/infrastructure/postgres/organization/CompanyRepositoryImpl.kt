package ru.ifmo.se.api.infrastructure.postgres.organization

import jakarta.persistence.criteria.Predicate
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.organization.Company
import ru.ifmo.se.api.domain.organization.CompanyFilter
import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.domain.organization.CompanyRepository
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxRepository
import ru.ifmo.se.api.infrastructure.postgres.common.toPageRequest
import ru.ifmo.se.api.infrastructure.postgres.common.toPageResult
import ru.ifmo.se.api.infrastructure.postgres.submission.JpaSubmissionRepository

@Repository
class CompanyRepositoryImpl(
    private val repo: JpaCompanyRepository,
    private val submissionRepo: JpaSubmissionRepository,
    private val outboxRepository: FileDeletionOutboxRepository,
    private val mapper: CompanyEntityMapper,
) : CompanyRepository {
    override fun findById(id: CompanyId): Company? = repo.findById(id.value).map(mapper::toDomain).orElse(null)

    override fun findAllById(ids: Iterable<CompanyId>): List<Company> =
        ids.map { it.value }.takeIf { it.isNotEmpty() }?.let { repo.findAllById(it).map(mapper::toDomain) } ?: emptyList()

    override fun findAll(
        filter: CompanyFilter,
        pageQuery: PageQuery,
    ): PageResult<Company> {
        val specification =
            Specification<CompanyEntity> { root, _, cb ->
                val predicates = mutableListOf<Predicate>()

                filter.search?.takeIf { it.isNotBlank() }?.let { query ->
                    val pattern = "%${query.trim().lowercase()}%"
                    predicates.add(cb.like(cb.lower(root.get("name")), pattern))
                }

                cb.and(*predicates.toTypedArray())
            }

        val pageable =
            pageQuery.toPageRequest {
                when (it) {
                    "name" -> "name"
                    "creationDate" -> "creationDate"
                    else -> "id"
                }
            }
        return repo.findAll(specification, pageable).toPageResult(mapper::toDomain)
    }

    override fun save(company: Company): Company = mapper.toDomain(repo.save(mapper.toEntity(company)))

    @Transactional
    override fun delete(company: Company) {
        val submissionKeys = submissionRepo.findSnapshotS3KeysByCompanyId(company.id.value)
        repo.deleteById(company.id.value)
        outboxRepository.enqueueAll(submissionKeys)
    }
}

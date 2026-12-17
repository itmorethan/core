package ru.ifmo.se.api.infrastructure.postgres.analytics

import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Repository
import ru.ifmo.se.api.domain.analytics.CoderReport
import ru.ifmo.se.api.domain.analytics.CoderReportRepository
import ru.ifmo.se.api.domain.person.PersonId

@Repository
class CoderReportRepositoryImpl(
    private val jpaCoderReportRepository: JpaCoderReportRepository,
    private val coderReportEntityMapper: CoderReportEntityMapper,
) : CoderReportRepository {
    @CacheEvict(value = ["coder_reports"], key = "#coderId")
    override fun saveAll(
        coderId: PersonId,
        reports: List<CoderReport>,
    ): List<CoderReport> =
        reports.map { report ->
            coderReportEntityMapper.toDomain(
                jpaCoderReportRepository.upsert(
                    id = report.id.value,
                    coderId = coderId.value,
                    countOpenedPr = report.metrics.countOpenedPr,
                    countClosedPr = report.metrics.countClosedPr,
                    countReviewedPr = report.metrics.countReviewedPr,
                    countCommits = report.metrics.countCommits,
                    reportDate = report.reportDate,
                ),
            )
        }

    @Cacheable(value = ["coder_reports"], key = "#coderId")
    override fun findByCoderId(coderId: PersonId): List<CoderReport> =
        jpaCoderReportRepository
            .findByCoderIdOrderByReportDateAsc(coderId.value)
            .map(coderReportEntityMapper::toDomain)
}

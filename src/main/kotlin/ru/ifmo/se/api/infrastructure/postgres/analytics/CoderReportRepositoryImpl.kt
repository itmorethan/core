package ru.ifmo.se.api.infrastructure.postgres.analytics

import org.springframework.cache.annotation.Cacheable
import org.springframework.data.redis.core.ScanOptions
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import ru.ifmo.se.api.domain.analytics.CoderReport
import ru.ifmo.se.api.domain.analytics.CoderReportRepository
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.infrastructure.cache.resolver.CoderReportsCacheKeyResolver
import java.time.LocalDate

@Repository
class CoderReportRepositoryImpl(
    private val jpaCoderReportRepository: JpaCoderReportRepository,
    private val coderReportEntityMapper: CoderReportEntityMapper,
    private val stringRedisTemplate: StringRedisTemplate,
    private val cacheKeyResolver: CoderReportsCacheKeyResolver,
) : CoderReportRepository {
    override fun saveAll(reports: List<CoderReport>): List<CoderReport> {
        if (reports.isEmpty()) return emptyList()
        val saved = reports.map(::upsertSingle)
        evictCacheForCoders(reports.mapTo(mutableSetOf()) { it.coderId })
        return saved
    }

    @Cacheable(
        value = ["coder_reports"],
        key = "#coderId + ':' + #from + ':' + #to",
    )
    override fun findByCoderIdAndReportDateBetween(
        coderId: PersonId,
        from: LocalDate,
        to: LocalDate,
    ): List<CoderReport> =
        jpaCoderReportRepository
            .findByCoderIdAndReportDateGreaterThanEqualAndReportDateLessThanEqualOrderByReportDateAsc(
                coderId.value,
                from,
                to,
            ).map(coderReportEntityMapper::toDomain)

    private fun upsertSingle(report: CoderReport): CoderReport =
        coderReportEntityMapper.toDomain(
            jpaCoderReportRepository.upsert(
                id = report.id.value,
                coderId = report.coderId.value,
                countOpenedPr = report.metrics.countOpenedPr,
                countClosedPr = report.metrics.countClosedPr,
                countReviewedPr = report.metrics.countReviewedPr,
                countCommits = report.metrics.countCommits,
                reportDate = report.reportDate,
            ),
        )

    private fun evictCacheForCoders(coderIds: Set<PersonId>) {
        val action = {
            coderIds.forEach { coderId ->
                val pattern = cacheKeyResolver.resolveKey("$coderId:*")
                val keys = mutableListOf<String>()
                stringRedisTemplate
                    .scan(
                        ScanOptions
                            .scanOptions()
                            .match(pattern)
                            .count(100)
                            .build(),
                    ).use { cursor ->
                        while (cursor.hasNext()) {
                            keys.add(cursor.next())
                        }
                    }
                if (keys.isNotEmpty()) {
                    stringRedisTemplate.delete(keys)
                }
            }
        }

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() {
                        runCatching { action() }
                    }
                },
            )
        } else {
            runCatching { action() }
        }
    }
}

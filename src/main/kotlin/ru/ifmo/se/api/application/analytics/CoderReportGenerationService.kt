package ru.ifmo.se.api.application.analytics

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.analytics.CoderReport
import ru.ifmo.se.api.domain.analytics.CoderReportId
import ru.ifmo.se.api.domain.analytics.CoderReportRepository
import ru.ifmo.se.api.domain.analytics.GitHubUserNotFoundException
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.LocalDate
import java.time.ZoneId

@Service
@WriteDataAccess
class CoderReportGenerationService(
    private val personRepository: PersonRepository,
    private val coderReportRepository: CoderReportRepository,
    private val gitHubActivityProvider: GitHubActivityProvider,
    private val taskQueue: CoderReportTaskQueue,
) {
    @Transactional
    fun generateReportsForCoder(
        coderId: PersonId,
        from: LocalDate,
        to: LocalDate,
    ): List<CoderReport> {
        if (from.isAfter(to)) return emptyList()

        val dev = personRepository.findById(coderId) ?: return emptyList()
        val username = dev.githubUsername?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()

        val metricsByDate =
            try {
                gitHubActivityProvider.fetchDailyActivityRange(username, from, to)
            } catch (_: GitHubUserNotFoundException) {
                return emptyList()
            }

        val reports =
            metricsByDate.map { (date, metrics) ->
                CoderReport(
                    id = CoderReportId.generate(),
                    coderId = dev.id,
                    metrics = metrics,
                    reportDate = date,
                )
            }

        return coderReportRepository.saveAll(dev.id, reports)
    }

    @Transactional
    fun reconcileReports(lookbackDays: Long): Int {
        val today = LocalDate.now(ZONE_MOSCOW)
        val to = today.minusDays(1)
        val from = today.minusDays(lookbackDays.coerceAtLeast(1))

        val tasks =
            personRepository
                .findAllByRoleIn(TRACKED_ROLES)
                .filter { !it.githubUsername.isNullOrBlank() }
                .map { dev -> CoderReportTask(dev.id, from, to) }

        return taskQueue.enqueueAll(tasks)
    }

    companion object {
        val ZONE_MOSCOW: ZoneId = ZoneId.of("Europe/Moscow")
        private val TRACKED_ROLES: Set<PersonRole> = setOf(PersonRole.DEVELOPER, PersonRole.TEAM_LEAD)
    }
}

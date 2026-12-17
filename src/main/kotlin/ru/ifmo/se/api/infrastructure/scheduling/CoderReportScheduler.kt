package ru.ifmo.se.api.infrastructure.scheduling

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.analytics.CoderReportGenerationService
import ru.ifmo.se.api.infrastructure.redis.analytics.CoderReportQueueProperties

@Component
class CoderReportScheduler(
    private val coderReportGenerationService: CoderReportGenerationService,
    private val properties: CoderReportQueueProperties,
) {
    @Scheduled(fixedDelayString = "\${app.coder-report-queue.reconcile.delay-ms}")
    @ConditionalOnProperty(
        name = ["app.coder-report-queue.reconcile.enabled"],
        havingValue = "true",
    )
    @SchedulerLock(
        name = "CoderReportScheduler_reconcileMissingReports",
        lockAtMostFor = "PT30M",
        lockAtLeastFor = "PT5M",
    )
    fun reconcileMissingReports() {
        coderReportGenerationService.reconcileReports(properties.reconcile.lookbackDays)
    }
}

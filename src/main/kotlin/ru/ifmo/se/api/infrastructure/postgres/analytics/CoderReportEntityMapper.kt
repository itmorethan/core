package ru.ifmo.se.api.infrastructure.postgres.analytics

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.analytics.ActivityMetrics
import ru.ifmo.se.api.domain.analytics.CoderReport
import ru.ifmo.se.api.domain.analytics.CoderReportId
import ru.ifmo.se.api.domain.person.PersonId

@Component
class CoderReportEntityMapper {
    fun toDomain(entity: CoderReportEntity): CoderReport =
        CoderReport(
            id = CoderReportId(entity.id),
            coderId = PersonId(entity.coder.id),
            metrics =
                ActivityMetrics(
                    countOpenedPr = entity.countOpenedPr,
                    countClosedPr = entity.countClosedPr,
                    countReviewedPr = entity.countReviewedPr,
                    countCommits = entity.countCommits,
                ),
            reportDate = entity.reportDate,
        )
}

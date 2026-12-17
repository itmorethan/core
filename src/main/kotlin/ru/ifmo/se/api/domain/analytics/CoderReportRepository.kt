package ru.ifmo.se.api.domain.analytics

import ru.ifmo.se.api.domain.person.PersonId
import java.time.LocalDate

interface CoderReportRepository {
    fun saveAll(reports: List<CoderReport>): List<CoderReport>

    fun findByCoderIdAndReportDateBetween(
        coderId: PersonId,
        from: LocalDate,
        to: LocalDate,
    ): List<CoderReport>
}

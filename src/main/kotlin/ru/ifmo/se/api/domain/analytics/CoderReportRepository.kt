package ru.ifmo.se.api.domain.analytics

import ru.ifmo.se.api.domain.person.PersonId

interface CoderReportRepository {
    fun saveAll(
        coderId: PersonId,
        reports: List<CoderReport>,
    ): List<CoderReport>

    fun findByCoderId(coderId: PersonId): List<CoderReport>
}

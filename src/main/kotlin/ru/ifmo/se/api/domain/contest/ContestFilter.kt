package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.vacancy.VacancyId

data class ContestFilter(
    val vacancyId: VacancyId? = null,
    val participantId: PersonId? = null,
    val companyId: CompanyId? = null,
)

package ru.ifmo.se.api.domain.vacancy

import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.domain.person.SkillId
import java.time.Instant

data class VacancySummary(
    val id: VacancyId,
    val title: String,
    val summary: String?,
    val city: String?,
    val salaryFrom: Int?,
    val salaryTo: Int?,
    val experienceFrom: Int?,
    val experienceTo: Int?,
    val skillIds: List<SkillId>,
    val status: VacancyStatus,
    val createdAt: Instant,
    val companyId: CompanyId,
    val companyName: String,
)

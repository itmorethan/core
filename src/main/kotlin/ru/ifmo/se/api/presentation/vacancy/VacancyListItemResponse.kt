package ru.ifmo.se.api.presentation.vacancy

import ru.ifmo.se.api.domain.vacancy.VacancyStatus
import java.time.Instant
import java.util.UUID

data class VacancyListItemResponse(
    val id: UUID,
    val title: String,
    val summary: String?,
    val city: String?,
    val salaryFrom: Int?,
    val salaryTo: Int?,
    val experienceFrom: Int?,
    val experienceTo: Int?,
    val skillIds: List<UUID>,
    val status: VacancyStatus,
    val createdAt: Instant,
    val companyId: UUID,
    val companyName: String,
)

package ru.ifmo.se.api.presentation.person

import ru.ifmo.se.api.domain.vacancy.WorkFormat
import java.time.Instant
import java.util.UUID

data class FormResponse(
    val id: UUID,
    val name: String?,
    val university: String?,
    val motivation: String?,
    val petProjects: String?,
    val jobExp: String?,
    val workFormat: WorkFormat?,
    val skillIds: List<UUID> = emptyList(),
    val createdAt: Instant,
)

data class FormListItemResponse(
    val id: UUID,
    val name: String?,
    val university: String?,
    val motivation: String?,
    val petProjects: String?,
    val jobExp: String?,
    val workFormat: WorkFormat?,
    val skillIds: List<UUID> = emptyList(),
    val createdAt: Instant,
    val activeApplicationCount: Int,
    val editable: Boolean,
)

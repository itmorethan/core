package ru.ifmo.se.api.domain.person

import ru.ifmo.se.api.domain.vacancy.WorkFormat
import java.time.Instant
import java.util.UUID

data class Form(
    val id: FormId,
    val candidateId: PersonId,
    val name: String? = null,
    val university: String?,
    val motivation: String?,
    val petProjects: String?,
    val jobExp: String?,
    val workFormat: WorkFormat?,
    val skillIds: List<UUID> = emptyList(),
    val createdAt: Instant,
    val archivedAt: Instant? = null,
) {
    val isArchived: Boolean
        get() = archivedAt != null
}

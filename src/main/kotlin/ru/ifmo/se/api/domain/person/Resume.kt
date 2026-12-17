package ru.ifmo.se.api.domain.person

import java.time.Instant

data class Resume(
    val id: ResumeId,
    val candidateId: PersonId,
    val s3key: String,
    val filename: String,
    val createdAt: Instant,
    val archivedAt: Instant? = null,
) {
    val isArchived: Boolean
        get() = archivedAt != null
}

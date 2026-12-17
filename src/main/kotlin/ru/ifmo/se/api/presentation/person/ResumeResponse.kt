package ru.ifmo.se.api.presentation.person

import java.time.Instant
import java.util.UUID

data class ResumeResponse(
    val id: UUID,
    val filename: String,
    val createdAt: Instant,
)

data class ResumeListItemResponse(
    val id: UUID,
    val filename: String,
    val createdAt: Instant,
    val activeApplicationCount: Int,
)

package ru.ifmo.se.api.presentation.contest

import java.time.Instant
import java.util.UUID

data class ContestAttemptResponse(
    val id: UUID,
    val contestId: UUID,
    val personId: UUID,
    val attemptNumber: Int,
    val startedAt: Instant,
    val expiresAt: Instant,
    val finishedAt: Instant?,
    val active: Boolean,
)

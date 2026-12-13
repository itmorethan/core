package ru.ifmo.se.api.presentation.contest

import java.time.Duration
import java.util.UUID

data class ContestResponse(
    val id: UUID,
    val companyId: UUID,
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
)

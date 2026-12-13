package ru.ifmo.se.api.presentation.contest

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Duration
import java.util.UUID

data class ContestRequest(
    @field:NotBlank
    @field:Size(min = 1, max = 255)
    val name: String,
    val duration: Duration,
    @field:Min(1)
    val maxAttempts: Int = 1,
    val companyId: UUID? = null,
)

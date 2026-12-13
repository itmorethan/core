package ru.ifmo.se.api.application.contest

import ru.ifmo.se.api.domain.organization.CompanyId
import java.time.Duration

data class CreateContestCommand(
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
    val companyId: CompanyId? = null,
)

data class UpdateContestCommand(
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
)

package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.organization.CompanyId
import java.time.Duration

data class Contest(
    val id: ContestId,
    val companyId: CompanyId,
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
)

package ru.ifmo.se.api.application.analytics

import ru.ifmo.se.api.domain.analytics.ActivityMetrics
import java.time.LocalDate

interface GitHubActivityProvider {
    fun fetchDailyActivityRange(
        githubUsername: String,
        from: LocalDate,
        to: LocalDate,
    ): Map<LocalDate, ActivityMetrics>
}

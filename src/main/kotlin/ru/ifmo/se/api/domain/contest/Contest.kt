package ru.ifmo.se.api.domain.contest

import java.time.Duration

data class Contest(
    val id: ContestId,
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
)

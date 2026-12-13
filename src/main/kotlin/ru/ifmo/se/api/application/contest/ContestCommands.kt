package ru.ifmo.se.api.application.contest

import java.time.Duration

data class CreateContestCommand(
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
)

data class UpdateContestCommand(
    val name: String,
    val duration: Duration,
    val maxAttempts: Int,
)

package ru.ifmo.se.api.presentation.submission

import java.util.UUID

data class RunnerServerResponse(
    val id: UUID,
    val ip: String,
)

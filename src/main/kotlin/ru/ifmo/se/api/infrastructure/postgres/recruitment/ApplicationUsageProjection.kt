package ru.ifmo.se.api.infrastructure.postgres.recruitment

import java.util.UUID

interface ApplicationUsageProjection {
    val documentId: UUID
    val applicationCount: Long
}

package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.common.uuidV7
import java.util.UUID

@JvmInline
value class ContestAttemptId(
    val value: UUID,
) {
    override fun toString(): String = value.toString()

    companion object {
        fun generate(): ContestAttemptId = ContestAttemptId(uuidV7())

        fun from(raw: String): ContestAttemptId = ContestAttemptId(UUID.fromString(raw))

        fun fromOrNull(raw: String): ContestAttemptId? = runCatching { ContestAttemptId(UUID.fromString(raw)) }.getOrNull()
    }
}

package ru.ifmo.se.api.domain.storage

import ru.ifmo.se.api.domain.common.uuidV7
import java.util.UUID

@JvmInline
value class FileDeletionOutboxId(
    val value: UUID,
) {
    override fun toString(): String = value.toString()

    companion object {
        fun generate(): FileDeletionOutboxId = FileDeletionOutboxId(uuidV7())
    }
}

package ru.ifmo.se.api.domain.notification

import ru.ifmo.se.api.domain.common.uuidV7
import java.util.UUID

@JvmInline
value class NotificationId(
    val value: UUID,
) {
    companion object {
        fun generate(): NotificationId = NotificationId(uuidV7())
    }
}

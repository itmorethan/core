package ru.ifmo.se.api.domain.common

import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant
import java.util.UUID

interface Event {
    val eventId: UUID
    val occurredAt: Instant
    val actorId: PersonId?
}

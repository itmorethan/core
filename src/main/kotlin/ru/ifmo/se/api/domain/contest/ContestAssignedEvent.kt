package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.vacancy.VacancyId
import java.time.Instant
import java.util.UUID

data class ContestAssignedEvent(
    val contestId: ContestId,
    val contestName: String,
    val candidateId: PersonId,
    val vacancyId: VacancyId,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

package ru.ifmo.se.api.domain.recruitment

import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.vacancy.VacancyId
import java.time.Instant
import java.util.UUID

data class ApplicationStatusChangedEvent(
    val applicationId: ApplicationId,
    val candidateId: PersonId,
    val vacancyId: VacancyId,
    val vacancyTitle: String,
    val oldStatus: ApplicationStatus,
    val newStatus: ApplicationStatus,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

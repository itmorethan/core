package ru.ifmo.se.api.domain.vacancy

import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.domain.organization.TeamId
import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant
import java.util.UUID

data class VacancyCreatedEvent(
    val vacancyId: VacancyId,
    val vacancyTitle: String,
    val companyId: CompanyId,
    val teamId: TeamId,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class VacancyUpdatedEvent(
    val vacancyId: VacancyId,
    val vacancyTitle: String,
    val companyId: CompanyId,
    val teamId: TeamId,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class VacancyStatusChangedEvent(
    val vacancyId: VacancyId,
    val vacancyTitle: String,
    val companyId: CompanyId,
    val teamId: TeamId,
    val oldStatus: VacancyStatus,
    val newStatus: VacancyStatus,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

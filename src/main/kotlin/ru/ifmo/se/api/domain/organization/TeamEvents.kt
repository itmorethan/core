package ru.ifmo.se.api.domain.organization

import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.person.PersonId
import java.time.Instant
import java.util.UUID

data class TeamMemberAddedEvent(
    val teamId: TeamId,
    val teamName: String,
    val teamleadId: PersonId,
    val memberId: PersonId,
    val isHire: Boolean,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class TeamMemberRemovedEvent(
    val teamId: TeamId,
    val teamName: String,
    val teamleadId: PersonId,
    val memberId: PersonId,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class TeamMemberTransferredEvent(
    val fromTeamId: TeamId,
    val fromTeamName: String,
    val fromTeamleadId: PersonId,
    val toTeamId: TeamId,
    val toTeamName: String,
    val toTeamleadId: PersonId,
    val memberId: PersonId,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

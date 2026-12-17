package ru.ifmo.se.api.domain.interview

import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.recruitment.ApplicationId
import ru.ifmo.se.api.domain.vacancy.VacancyId
import java.time.Instant
import java.util.UUID

data class InterviewScheduledEvent(
    val interviewId: InterviewId,
    val applicationId: ApplicationId,
    val candidateId: PersonId,
    val teamleadId: PersonId,
    val vacancyId: VacancyId,
    val vacancyTitle: String,
    val scheduledStart: Instant,
    val scheduledEnd: Instant,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class InterviewRescheduledEvent(
    val interviewId: InterviewId,
    val candidateId: PersonId,
    val teamleadId: PersonId,
    val participantIds: Set<PersonId>,
    val vacancyTitle: String,
    val oldStart: Instant,
    val newStart: Instant,
    val newEnd: Instant,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class InterviewCancelledEvent(
    val interviewId: InterviewId,
    val candidateId: PersonId,
    val teamleadId: PersonId,
    val participantIds: Set<PersonId>,
    val vacancyTitle: String,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class InterviewParticipantInvitedEvent(
    val interviewId: InterviewId,
    val participantId: PersonId,
    val vacancyTitle: String,
    val scheduledStart: Instant,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class InterviewParticipantRemovedEvent(
    val interviewId: InterviewId,
    val participantId: PersonId,
    val vacancyTitle: String,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

data class InterviewFeedbackPublishedEvent(
    val feedbackId: InterviewFeedbackId,
    val interviewId: InterviewId,
    val applicationId: ApplicationId,
    val candidateId: PersonId,
    val vacancyTitle: String,
    val decision: InterviewDecision,
    override val actorId: PersonId?,
    override val eventId: UUID = uuidV7(),
    override val occurredAt: Instant = Instant.now(),
) : Event

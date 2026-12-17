package ru.ifmo.se.api.infrastructure.outbox

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.contest.ContestAssignedEvent
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.interview.InterviewCancelledEvent
import ru.ifmo.se.api.domain.interview.InterviewDecision
import ru.ifmo.se.api.domain.interview.InterviewFeedbackId
import ru.ifmo.se.api.domain.interview.InterviewFeedbackPublishedEvent
import ru.ifmo.se.api.domain.interview.InterviewId
import ru.ifmo.se.api.domain.interview.InterviewParticipantInvitedEvent
import ru.ifmo.se.api.domain.interview.InterviewParticipantRemovedEvent
import ru.ifmo.se.api.domain.interview.InterviewRescheduledEvent
import ru.ifmo.se.api.domain.interview.InterviewScheduledEvent
import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.domain.organization.TeamId
import ru.ifmo.se.api.domain.organization.TeamMemberAddedEvent
import ru.ifmo.se.api.domain.organization.TeamMemberRemovedEvent
import ru.ifmo.se.api.domain.organization.TeamMemberTransferredEvent
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.recruitment.ApplicationId
import ru.ifmo.se.api.domain.recruitment.ApplicationStatus
import ru.ifmo.se.api.domain.recruitment.ApplicationStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyCreatedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyId
import ru.ifmo.se.api.domain.vacancy.VacancyStatus
import ru.ifmo.se.api.domain.vacancy.VacancyStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyUpdatedEvent
import tools.jackson.databind.ObjectMapper
import java.time.Instant
import java.util.UUID

@Component
class EventOutboxEntityMapper(
    private val objectMapper: ObjectMapper,
) {
    fun toEntity(event: Event): EventOutboxEntity {
        val (eventType, payloadObj) =
            when (event) {
                is ApplicationStatusChangedEvent -> {
                    APPLICATION_STATUS_CHANGED to
                        ApplicationStatusChangedPayload(
                            applicationId = event.applicationId.value,
                            candidateId = event.candidateId.value,
                            vacancyId = event.vacancyId.value,
                            vacancyTitle = event.vacancyTitle,
                            oldStatus = event.oldStatus,
                            newStatus = event.newStatus,
                            actorId = event.actorId?.value,
                        )
                }

                is ContestAssignedEvent -> {
                    CONTEST_ASSIGNED to
                        ContestAssignedPayload(
                            contestId = event.contestId.value,
                            contestName = event.contestName,
                            candidateId = event.candidateId.value,
                            vacancyId = event.vacancyId.value,
                            actorId = event.actorId?.value,
                        )
                }

                is InterviewScheduledEvent -> {
                    INTERVIEW_SCHEDULED to
                        InterviewScheduledPayload(
                            interviewId = event.interviewId.value,
                            applicationId = event.applicationId.value,
                            candidateId = event.candidateId.value,
                            teamleadId = event.teamleadId.value,
                            vacancyId = event.vacancyId.value,
                            vacancyTitle = event.vacancyTitle,
                            scheduledStart = event.scheduledStart,
                            scheduledEnd = event.scheduledEnd,
                            actorId = event.actorId?.value,
                        )
                }

                is InterviewRescheduledEvent -> {
                    INTERVIEW_RESCHEDULED to
                        InterviewRescheduledPayload(
                            interviewId = event.interviewId.value,
                            candidateId = event.candidateId.value,
                            teamleadId = event.teamleadId.value,
                            participantIds = event.participantIds.map { it.value },
                            vacancyTitle = event.vacancyTitle,
                            oldStart = event.oldStart,
                            newStart = event.newStart,
                            newEnd = event.newEnd,
                            actorId = event.actorId?.value,
                        )
                }

                is InterviewCancelledEvent -> {
                    INTERVIEW_CANCELLED to
                        InterviewCancelledPayload(
                            interviewId = event.interviewId.value,
                            candidateId = event.candidateId.value,
                            teamleadId = event.teamleadId.value,
                            participantIds = event.participantIds.map { it.value },
                            vacancyTitle = event.vacancyTitle,
                            actorId = event.actorId?.value,
                        )
                }

                is InterviewParticipantInvitedEvent -> {
                    INTERVIEW_PARTICIPANT_INVITED to
                        InterviewParticipantInvitedPayload(
                            interviewId = event.interviewId.value,
                            participantId = event.participantId.value,
                            vacancyTitle = event.vacancyTitle,
                            scheduledStart = event.scheduledStart,
                            actorId = event.actorId?.value,
                        )
                }

                is InterviewParticipantRemovedEvent -> {
                    INTERVIEW_PARTICIPANT_REMOVED to
                        InterviewParticipantRemovedPayload(
                            interviewId = event.interviewId.value,
                            participantId = event.participantId.value,
                            vacancyTitle = event.vacancyTitle,
                            actorId = event.actorId?.value,
                        )
                }

                is InterviewFeedbackPublishedEvent -> {
                    INTERVIEW_FEEDBACK_PUBLISHED to
                        InterviewFeedbackPublishedPayload(
                            feedbackId = event.feedbackId.value,
                            interviewId = event.interviewId.value,
                            applicationId = event.applicationId.value,
                            candidateId = event.candidateId.value,
                            vacancyTitle = event.vacancyTitle,
                            decision = event.decision,
                            actorId = event.actorId?.value,
                        )
                }

                is TeamMemberAddedEvent -> {
                    TEAM_MEMBER_ADDED to
                        TeamMemberAddedPayload(
                            teamId = event.teamId.value,
                            teamName = event.teamName,
                            teamleadId = event.teamleadId.value,
                            memberId = event.memberId.value,
                            isHire = event.isHire,
                            actorId = event.actorId?.value,
                        )
                }

                is TeamMemberRemovedEvent -> {
                    TEAM_MEMBER_REMOVED to
                        TeamMemberRemovedPayload(
                            teamId = event.teamId.value,
                            teamName = event.teamName,
                            teamleadId = event.teamleadId.value,
                            memberId = event.memberId.value,
                            actorId = event.actorId?.value,
                        )
                }

                is TeamMemberTransferredEvent -> {
                    TEAM_MEMBER_TRANSFERRED to
                        TeamMemberTransferredPayload(
                            fromTeamId = event.fromTeamId.value,
                            fromTeamName = event.fromTeamName,
                            fromTeamleadId = event.fromTeamleadId.value,
                            toTeamId = event.toTeamId.value,
                            toTeamName = event.toTeamName,
                            toTeamleadId = event.toTeamleadId.value,
                            memberId = event.memberId.value,
                            actorId = event.actorId?.value,
                        )
                }

                is VacancyCreatedEvent -> {
                    VACANCY_CREATED to
                        VacancyChangedPayload(
                            vacancyId = event.vacancyId.value,
                            vacancyTitle = event.vacancyTitle,
                            companyId = event.companyId.value,
                            teamId = event.teamId.value,
                            actorId = event.actorId?.value,
                        )
                }

                is VacancyUpdatedEvent -> {
                    VACANCY_UPDATED to
                        VacancyChangedPayload(
                            vacancyId = event.vacancyId.value,
                            vacancyTitle = event.vacancyTitle,
                            companyId = event.companyId.value,
                            teamId = event.teamId.value,
                            actorId = event.actorId?.value,
                        )
                }

                is VacancyStatusChangedEvent -> {
                    VACANCY_STATUS_CHANGED to
                        VacancyStatusChangedPayload(
                            vacancyId = event.vacancyId.value,
                            vacancyTitle = event.vacancyTitle,
                            companyId = event.companyId.value,
                            teamId = event.teamId.value,
                            oldStatus = event.oldStatus,
                            newStatus = event.newStatus,
                            actorId = event.actorId?.value,
                        )
                }

                else -> {
                    throw IllegalArgumentException("Unsupported event type: ${event::class.qualifiedName}")
                }
            }

        return EventOutboxEntity(
            id = event.eventId,
            eventType = eventType,
            payload = objectMapper.writeValueAsString(payloadObj),
            occurredAt = event.occurredAt,
        )
    }

    fun toDomain(entity: EventOutboxEntity): Event =
        when (entity.eventType) {
            APPLICATION_STATUS_CHANGED -> {
                val data = objectMapper.readValue(entity.payload, ApplicationStatusChangedPayload::class.java)
                ApplicationStatusChangedEvent(
                    applicationId = ApplicationId(data.applicationId),
                    candidateId = PersonId(data.candidateId),
                    vacancyId = VacancyId(data.vacancyId),
                    vacancyTitle = data.vacancyTitle,
                    oldStatus = data.oldStatus,
                    newStatus = data.newStatus,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            CONTEST_ASSIGNED -> {
                val data = objectMapper.readValue(entity.payload, ContestAssignedPayload::class.java)
                ContestAssignedEvent(
                    contestId = ContestId(data.contestId),
                    contestName = data.contestName,
                    candidateId = PersonId(data.candidateId),
                    vacancyId = VacancyId(data.vacancyId),
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            INTERVIEW_SCHEDULED -> {
                val data = objectMapper.readValue(entity.payload, InterviewScheduledPayload::class.java)
                InterviewScheduledEvent(
                    interviewId = InterviewId(data.interviewId),
                    applicationId = ApplicationId(data.applicationId),
                    candidateId = PersonId(data.candidateId),
                    teamleadId = PersonId(data.teamleadId),
                    vacancyId = VacancyId(data.vacancyId),
                    vacancyTitle = data.vacancyTitle,
                    scheduledStart = data.scheduledStart,
                    scheduledEnd = data.scheduledEnd,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            INTERVIEW_RESCHEDULED -> {
                val data = objectMapper.readValue(entity.payload, InterviewRescheduledPayload::class.java)
                InterviewRescheduledEvent(
                    interviewId = InterviewId(data.interviewId),
                    candidateId = PersonId(data.candidateId),
                    teamleadId = PersonId(data.teamleadId),
                    participantIds = data.participantIds.map(::PersonId).toSet(),
                    vacancyTitle = data.vacancyTitle,
                    oldStart = data.oldStart,
                    newStart = data.newStart,
                    newEnd = data.newEnd,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            INTERVIEW_CANCELLED -> {
                val data = objectMapper.readValue(entity.payload, InterviewCancelledPayload::class.java)
                InterviewCancelledEvent(
                    interviewId = InterviewId(data.interviewId),
                    candidateId = PersonId(data.candidateId),
                    teamleadId = PersonId(data.teamleadId),
                    participantIds = data.participantIds.map(::PersonId).toSet(),
                    vacancyTitle = data.vacancyTitle,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            INTERVIEW_PARTICIPANT_INVITED -> {
                val data = objectMapper.readValue(entity.payload, InterviewParticipantInvitedPayload::class.java)
                InterviewParticipantInvitedEvent(
                    interviewId = InterviewId(data.interviewId),
                    participantId = PersonId(data.participantId),
                    vacancyTitle = data.vacancyTitle,
                    scheduledStart = data.scheduledStart,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            INTERVIEW_PARTICIPANT_REMOVED -> {
                val data = objectMapper.readValue(entity.payload, InterviewParticipantRemovedPayload::class.java)
                InterviewParticipantRemovedEvent(
                    interviewId = InterviewId(data.interviewId),
                    participantId = PersonId(data.participantId),
                    vacancyTitle = data.vacancyTitle,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            INTERVIEW_FEEDBACK_PUBLISHED -> {
                val data = objectMapper.readValue(entity.payload, InterviewFeedbackPublishedPayload::class.java)
                InterviewFeedbackPublishedEvent(
                    feedbackId = InterviewFeedbackId(data.feedbackId),
                    interviewId = InterviewId(data.interviewId),
                    applicationId = ApplicationId(data.applicationId),
                    candidateId = PersonId(data.candidateId),
                    vacancyTitle = data.vacancyTitle,
                    decision = data.decision,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            TEAM_MEMBER_ADDED -> {
                val data = objectMapper.readValue(entity.payload, TeamMemberAddedPayload::class.java)
                TeamMemberAddedEvent(
                    teamId = TeamId(data.teamId),
                    teamName = data.teamName,
                    teamleadId = PersonId(data.teamleadId),
                    memberId = PersonId(data.memberId),
                    isHire = data.isHire,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            TEAM_MEMBER_REMOVED -> {
                val data = objectMapper.readValue(entity.payload, TeamMemberRemovedPayload::class.java)
                TeamMemberRemovedEvent(
                    teamId = TeamId(data.teamId),
                    teamName = data.teamName,
                    teamleadId = PersonId(data.teamleadId),
                    memberId = PersonId(data.memberId),
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            TEAM_MEMBER_TRANSFERRED -> {
                val data = objectMapper.readValue(entity.payload, TeamMemberTransferredPayload::class.java)
                TeamMemberTransferredEvent(
                    fromTeamId = TeamId(data.fromTeamId),
                    fromTeamName = data.fromTeamName,
                    fromTeamleadId = PersonId(data.fromTeamleadId),
                    toTeamId = TeamId(data.toTeamId),
                    toTeamName = data.toTeamName,
                    toTeamleadId = PersonId(data.toTeamleadId),
                    memberId = PersonId(data.memberId),
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            VACANCY_CREATED -> {
                val data = objectMapper.readValue(entity.payload, VacancyChangedPayload::class.java)
                VacancyCreatedEvent(
                    vacancyId = VacancyId(data.vacancyId),
                    vacancyTitle = data.vacancyTitle,
                    companyId = CompanyId(data.companyId),
                    teamId = TeamId(data.teamId),
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            VACANCY_UPDATED -> {
                val data = objectMapper.readValue(entity.payload, VacancyChangedPayload::class.java)
                VacancyUpdatedEvent(
                    vacancyId = VacancyId(data.vacancyId),
                    vacancyTitle = data.vacancyTitle,
                    companyId = CompanyId(data.companyId),
                    teamId = TeamId(data.teamId),
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            VACANCY_STATUS_CHANGED -> {
                val data = objectMapper.readValue(entity.payload, VacancyStatusChangedPayload::class.java)
                VacancyStatusChangedEvent(
                    vacancyId = VacancyId(data.vacancyId),
                    vacancyTitle = data.vacancyTitle,
                    companyId = CompanyId(data.companyId),
                    teamId = TeamId(data.teamId),
                    oldStatus = data.oldStatus,
                    newStatus = data.newStatus,
                    actorId = data.actorId?.let(::PersonId),
                    eventId = entity.id,
                    occurredAt = entity.occurredAt,
                )
            }

            else -> {
                throw IllegalArgumentException("Unknown outbox event type: ${entity.eventType}")
            }
        }

    private data class ApplicationStatusChangedPayload(
        val applicationId: UUID,
        val candidateId: UUID,
        val vacancyId: UUID,
        val vacancyTitle: String,
        val oldStatus: ApplicationStatus,
        val newStatus: ApplicationStatus,
        val actorId: UUID? = null,
    )

    private data class ContestAssignedPayload(
        val contestId: UUID,
        val contestName: String,
        val candidateId: UUID,
        val vacancyId: UUID,
        val actorId: UUID? = null,
    )

    private data class InterviewScheduledPayload(
        val interviewId: UUID,
        val applicationId: UUID,
        val candidateId: UUID,
        val teamleadId: UUID,
        val vacancyId: UUID,
        val vacancyTitle: String,
        val scheduledStart: Instant,
        val scheduledEnd: Instant,
        val actorId: UUID? = null,
    )

    private data class InterviewRescheduledPayload(
        val interviewId: UUID,
        val candidateId: UUID,
        val teamleadId: UUID,
        val participantIds: List<UUID>,
        val vacancyTitle: String,
        val oldStart: Instant,
        val newStart: Instant,
        val newEnd: Instant,
        val actorId: UUID? = null,
    )

    private data class InterviewCancelledPayload(
        val interviewId: UUID,
        val candidateId: UUID,
        val teamleadId: UUID,
        val participantIds: List<UUID>,
        val vacancyTitle: String,
        val actorId: UUID? = null,
    )

    private data class InterviewParticipantInvitedPayload(
        val interviewId: UUID,
        val participantId: UUID,
        val vacancyTitle: String,
        val scheduledStart: Instant,
        val actorId: UUID? = null,
    )

    private data class InterviewParticipantRemovedPayload(
        val interviewId: UUID,
        val participantId: UUID,
        val vacancyTitle: String,
        val actorId: UUID? = null,
    )

    private data class InterviewFeedbackPublishedPayload(
        val feedbackId: UUID,
        val interviewId: UUID,
        val applicationId: UUID,
        val candidateId: UUID,
        val vacancyTitle: String,
        val decision: InterviewDecision,
        val actorId: UUID? = null,
    )

    private data class TeamMemberAddedPayload(
        val teamId: UUID,
        val teamName: String,
        val teamleadId: UUID,
        val memberId: UUID,
        val isHire: Boolean,
        val actorId: UUID? = null,
    )

    private data class TeamMemberRemovedPayload(
        val teamId: UUID,
        val teamName: String,
        val teamleadId: UUID,
        val memberId: UUID,
        val actorId: UUID? = null,
    )

    private data class TeamMemberTransferredPayload(
        val fromTeamId: UUID,
        val fromTeamName: String,
        val fromTeamleadId: UUID,
        val toTeamId: UUID,
        val toTeamName: String,
        val toTeamleadId: UUID,
        val memberId: UUID,
        val actorId: UUID? = null,
    )

    private data class VacancyChangedPayload(
        val vacancyId: UUID,
        val vacancyTitle: String,
        val companyId: UUID,
        val teamId: UUID,
        val actorId: UUID? = null,
    )

    private data class VacancyStatusChangedPayload(
        val vacancyId: UUID,
        val vacancyTitle: String,
        val companyId: UUID,
        val teamId: UUID,
        val oldStatus: VacancyStatus,
        val newStatus: VacancyStatus,
        val actorId: UUID? = null,
    )

    companion object {
        const val APPLICATION_STATUS_CHANGED = "APPLICATION_STATUS_CHANGED"
        const val CONTEST_ASSIGNED = "CONTEST_ASSIGNED"
        const val INTERVIEW_SCHEDULED = "INTERVIEW_SCHEDULED"
        const val INTERVIEW_RESCHEDULED = "INTERVIEW_RESCHEDULED"
        const val INTERVIEW_CANCELLED = "INTERVIEW_CANCELLED"
        const val INTERVIEW_PARTICIPANT_INVITED = "INTERVIEW_PARTICIPANT_INVITED"
        const val INTERVIEW_PARTICIPANT_REMOVED = "INTERVIEW_PARTICIPANT_REMOVED"
        const val INTERVIEW_FEEDBACK_PUBLISHED = "INTERVIEW_FEEDBACK_PUBLISHED"
        const val TEAM_MEMBER_ADDED = "TEAM_MEMBER_ADDED"
        const val TEAM_MEMBER_REMOVED = "TEAM_MEMBER_REMOVED"
        const val TEAM_MEMBER_TRANSFERRED = "TEAM_MEMBER_TRANSFERRED"
        const val VACANCY_CREATED = "VACANCY_CREATED"
        const val VACANCY_UPDATED = "VACANCY_UPDATED"
        const val VACANCY_STATUS_CHANGED = "VACANCY_STATUS_CHANGED"
    }
}

package ru.ifmo.se.api.application.notification

import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.common.EventHandler
import ru.ifmo.se.api.domain.common.Event
import ru.ifmo.se.api.domain.contest.ContestAssignedEvent
import ru.ifmo.se.api.domain.interview.InterviewCancelledEvent
import ru.ifmo.se.api.domain.interview.InterviewDecision
import ru.ifmo.se.api.domain.interview.InterviewFeedbackPublishedEvent
import ru.ifmo.se.api.domain.interview.InterviewParticipantInvitedEvent
import ru.ifmo.se.api.domain.interview.InterviewParticipantRemovedEvent
import ru.ifmo.se.api.domain.interview.InterviewRescheduledEvent
import ru.ifmo.se.api.domain.interview.InterviewScheduledEvent
import ru.ifmo.se.api.domain.notification.NotificationType
import ru.ifmo.se.api.domain.organization.TeamMemberAddedEvent
import ru.ifmo.se.api.domain.organization.TeamMemberRemovedEvent
import ru.ifmo.se.api.domain.organization.TeamMemberTransferredEvent
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.recruitment.ApplicationStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyCreatedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyStatus
import ru.ifmo.se.api.domain.vacancy.VacancyStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyUpdatedEvent

@Component
class NotificationEventHandler(
    private val personRepository: PersonRepository,
    private val deliveryService: NotificationDeliveryService,
) : EventHandler {
    override fun handle(event: Event) {
        val drafts =
            when (event) {
                is ApplicationStatusChangedEvent -> handleApplicationStatusChanged(event)
                is ContestAssignedEvent -> handleContestAssigned(event)
                is InterviewScheduledEvent -> handleInterviewScheduled(event)
                is InterviewRescheduledEvent -> handleInterviewRescheduled(event)
                is InterviewCancelledEvent -> handleInterviewCancelled(event)
                is InterviewParticipantInvitedEvent -> handleInterviewParticipantInvited(event)
                is InterviewParticipantRemovedEvent -> handleInterviewParticipantRemoved(event)
                is InterviewFeedbackPublishedEvent -> handleInterviewFeedbackPublished(event)
                is TeamMemberAddedEvent -> handleTeamMemberAdded(event)
                is TeamMemberRemovedEvent -> handleTeamMemberRemoved(event)
                is TeamMemberTransferredEvent -> handleTeamMemberTransferred(event)
                is VacancyCreatedEvent -> handleVacancyCreated(event)
                is VacancyUpdatedEvent -> handleVacancyUpdated(event)
                is VacancyStatusChangedEvent -> handleVacancyStatusChanged(event)
                else -> emptyList()
            }
        deliveryService.deliver(drafts)
    }

    private fun handleApplicationStatusChanged(event: ApplicationStatusChangedEvent): List<NotificationDraft> {
        val candidate = personRepository.findById(event.candidateId) ?: return emptyList()

        return listOf(
            draft(
                recipient = candidate,
                type = NotificationType.APPLICATION_STATUS_CHANGED,
                title = "Статус отклика изменён",
                message = "Статус вашего отклика на вакансию «${event.vacancyTitle}» изменён на ${event.newStatus.name}.",
                link = "/applications/${event.applicationId.value}",
                event = event,
            ),
        )
    }

    private fun handleContestAssigned(event: ContestAssignedEvent): List<NotificationDraft> {
        val candidate = personRepository.findById(event.candidateId) ?: return emptyList()

        return listOf(
            draft(
                recipient = candidate,
                type = NotificationType.CONTEST_ASSIGNED,
                title = "Назначен контест",
                message = "Вам назначен контест «${event.contestName}».",
                link = "/contests/${event.contestId.value}",
                event = event,
            ),
        )
    }

    private fun handleInterviewScheduled(event: InterviewScheduledEvent): List<NotificationDraft> {
        val persons = loadPersons(listOf(event.candidateId, event.teamleadId))
        val link = "/interviews/${event.interviewId.value}"

        return listOfNotNull(
            persons[event.candidateId]?.let {
                draft(
                    recipient = it,
                    type = NotificationType.INTERVIEW_SCHEDULED,
                    title = "Назначено интервью",
                    message = "Вам назначено интервью по вакансии «${event.vacancyTitle}».",
                    link = link,
                    event = event,
                )
            },
            persons[event.teamleadId]?.let {
                draft(
                    recipient = it,
                    type = NotificationType.INTERVIEW_SCHEDULED,
                    title = "Назначено интервью",
                    message = "Назначено интервью с вашим участием по вакансии «${event.vacancyTitle}».",
                    link = link,
                    event = event,
                )
            },
        )
    }

    private fun handleInterviewRescheduled(event: InterviewRescheduledEvent): List<NotificationDraft> {
        val recipientIds =
            buildSet {
                add(event.candidateId)
                add(event.teamleadId)
                addAll(event.participantIds)
            }
        val persons = loadPersons(recipientIds)
        val link = "/interviews/${event.interviewId.value}"

        return recipientIds.mapNotNull { id ->
            persons[id]?.let { person ->
                draft(
                    recipient = person,
                    type = NotificationType.INTERVIEW_RESCHEDULED,
                    title = "Интервью перенесено",
                    message = "Интервью по вакансии «${event.vacancyTitle}» перенесено на другое время.",
                    link = link,
                    event = event,
                )
            }
        }
    }

    private fun handleInterviewCancelled(event: InterviewCancelledEvent): List<NotificationDraft> {
        val recipientIds =
            buildSet {
                add(event.candidateId)
                add(event.teamleadId)
                addAll(event.participantIds)
            }
        val persons = loadPersons(recipientIds)

        return recipientIds.mapNotNull { id ->
            persons[id]?.let { person ->
                val link = if (id == event.candidateId) "/interviews" else "/interviews/${event.interviewId.value}"
                draft(
                    recipient = person,
                    type = NotificationType.INTERVIEW_CANCELLED,
                    title = "Интервью отменено",
                    message = "Интервью по вакансии «${event.vacancyTitle}» было отменено.",
                    link = link,
                    event = event,
                )
            }
        }
    }

    private fun handleInterviewParticipantInvited(event: InterviewParticipantInvitedEvent): List<NotificationDraft> {
        val participant = personRepository.findById(event.participantId) ?: return emptyList()

        return listOf(
            draft(
                recipient = participant,
                type = NotificationType.INTERVIEW_PARTICIPANT_INVITED,
                title = "Приглашение на интервью",
                message = "Вы приглашены на интервью по вакансии «${event.vacancyTitle}».",
                link = "/interviews/${event.interviewId.value}",
                event = event,
            ),
        )
    }

    private fun handleInterviewParticipantRemoved(event: InterviewParticipantRemovedEvent): List<NotificationDraft> {
        val participant = personRepository.findById(event.participantId) ?: return emptyList()

        return listOf(
            draft(
                recipient = participant,
                type = NotificationType.INTERVIEW_PARTICIPANT_REMOVED,
                title = "Участие в интервью отменено",
                message = "Вы исключены из участников интервью по вакансии «${event.vacancyTitle}».",
                link = "/interviews/${event.interviewId.value}",
                event = event,
            ),
        )
    }

    private fun handleInterviewFeedbackPublished(event: InterviewFeedbackPublishedEvent): List<NotificationDraft> {
        val candidate = personRepository.findById(event.candidateId) ?: return emptyList()
        val decisionLabel =
            when (event.decision) {
                InterviewDecision.HIRE -> "оффер"
                InterviewDecision.NO_HIRE -> "отказ"
                InterviewDecision.NEXT_STAGE -> "следующий этап"
            }

        return listOf(
            draft(
                recipient = candidate,
                type = NotificationType.INTERVIEW_FEEDBACK_PUBLISHED,
                title = "Опубликован фидбек по интервью",
                message = "По интервью на вакансию «${event.vacancyTitle}» опубликован фидбек (решение: $decisionLabel).",
                link = "/applications/${event.applicationId.value}",
                event = event,
            ),
        )
    }

    private fun handleTeamMemberAdded(event: TeamMemberAddedEvent): List<NotificationDraft> {
        val persons = loadPersons(listOf(event.memberId, event.teamleadId))
        val link = "/teams/${event.teamId.value}"
        val memberName = persons[event.memberId]?.name ?: "Новый участник"

        return listOfNotNull(
            persons[event.memberId]?.let { member ->
                draft(
                    recipient = member,
                    type = if (event.isHire) NotificationType.TEAM_ENROLLED else NotificationType.TEAM_MEMBER_ADDED,
                    title = if (event.isHire) "Зачисление в команду" else "Добавление в команду",
                    message =
                        if (event.isHire) {
                            "Вы зачислены в команду «${event.teamName}»."
                        } else {
                            "Вы добавлены в команду «${event.teamName}»."
                        },
                    link = link,
                    event = event,
                )
            },
            persons[event.teamleadId]
                ?.takeIf { event.teamleadId != event.memberId }
                ?.let { teamlead ->
                    draft(
                        recipient = teamlead,
                        type = NotificationType.TEAM_MEMBER_ADDED,
                        title = "Новый участник в команде",
                        message = "$memberName добавлен(а) в вашу команду «${event.teamName}».",
                        link = link,
                        event = event,
                    )
                },
        )
    }

    private fun handleTeamMemberRemoved(event: TeamMemberRemovedEvent): List<NotificationDraft> {
        val persons = loadPersons(listOf(event.memberId, event.teamleadId))
        val link = "/teams/${event.teamId.value}"
        val memberName = persons[event.memberId]?.name ?: "Участник"

        return listOfNotNull(
            persons[event.memberId]?.let { member ->
                draft(
                    recipient = member,
                    type = NotificationType.TEAM_MEMBER_REMOVED,
                    title = "Исключение из команды",
                    message = "Вы исключены из команды «${event.teamName}».",
                    link = link,
                    event = event,
                )
            },
            persons[event.teamleadId]
                ?.takeIf { event.teamleadId != event.memberId }
                ?.let { teamlead ->
                    draft(
                        recipient = teamlead,
                        type = NotificationType.TEAM_MEMBER_REMOVED,
                        title = "Участник исключён из команды",
                        message = "$memberName исключён(а) из вашей команды «${event.teamName}».",
                        link = link,
                        event = event,
                    )
                },
        )
    }

    private fun handleTeamMemberTransferred(event: TeamMemberTransferredEvent): List<NotificationDraft> {
        val persons = loadPersons(listOf(event.memberId, event.fromTeamleadId, event.toTeamleadId))
        val memberName = persons[event.memberId]?.name ?: "Участник"

        return listOfNotNull(
            persons[event.memberId]?.let { member ->
                draft(
                    recipient = member,
                    type = NotificationType.TEAM_MEMBER_TRANSFERRED,
                    title = "Перевод в другую команду",
                    message = "Вы переведены из команды «${event.fromTeamName}» в команду «${event.toTeamName}».",
                    link = "/teams/${event.toTeamId.value}",
                    event = event,
                )
            },
            persons[event.fromTeamleadId]
                ?.takeIf { event.fromTeamleadId != event.memberId }
                ?.let { oldLead ->
                    draft(
                        recipient = oldLead,
                        type = NotificationType.TEAM_MEMBER_REMOVED,
                        title = "Участник переведён из команды",
                        message = "$memberName переведён(а) из вашей команды «${event.fromTeamName}».",
                        link = "/teams/${event.fromTeamId.value}",
                        event = event,
                    )
                },
            persons[event.toTeamleadId]
                ?.takeIf { event.toTeamleadId != event.memberId }
                ?.let { newLead ->
                    draft(
                        recipient = newLead,
                        type = NotificationType.TEAM_MEMBER_ADDED,
                        title = "Новый участник в команде",
                        message = "$memberName переведён(а) в вашу команду «${event.toTeamName}».",
                        link = "/teams/${event.toTeamId.value}",
                        event = event,
                    )
                },
        )
    }

    private fun handleVacancyCreated(event: VacancyCreatedEvent): List<NotificationDraft> =
        personRepository
            .findAllByCompanyIdAndRole(event.companyId, PersonRole.HR)
            .map { hr ->
                draft(
                    recipient = hr,
                    type = NotificationType.VACANCY_CREATED,
                    title = "Создана вакансия",
                    message = "Создана новая вакансия «${event.vacancyTitle}».",
                    link = "/vacancies/${event.vacancyId.value}",
                    event = event,
                )
            }

    private fun handleVacancyUpdated(event: VacancyUpdatedEvent): List<NotificationDraft> =
        personRepository
            .findAllByCompanyIdAndRole(event.companyId, PersonRole.HR)
            .map { hr ->
                draft(
                    recipient = hr,
                    type = NotificationType.VACANCY_UPDATED,
                    title = "Вакансия отредактирована",
                    message = "Вакансия «${event.vacancyTitle}» была отредактирована.",
                    link = "/vacancies/${event.vacancyId.value}",
                    event = event,
                )
            }

    private fun handleVacancyStatusChanged(event: VacancyStatusChangedEvent): List<NotificationDraft> {
        val (type, title, action) =
            when (event.newStatus) {
                VacancyStatus.OPEN -> Triple(NotificationType.VACANCY_OPENED, "Вакансия открыта", "открыта")
                VacancyStatus.CLOSED -> Triple(NotificationType.VACANCY_CLOSED, "Вакансия закрыта", "закрыта")
                VacancyStatus.ARCHIVE -> Triple(NotificationType.VACANCY_ARCHIVED, "Вакансия в архиве", "переведена в архив")
                VacancyStatus.DRAFT -> return emptyList()
            }

        return personRepository
            .findAllByCompanyIdAndRole(event.companyId, PersonRole.HR)
            .map { hr ->
                draft(
                    recipient = hr,
                    type = type,
                    title = title,
                    message = "Вакансия «${event.vacancyTitle}» $action.",
                    link = "/vacancies/${event.vacancyId.value}",
                    event = event,
                )
            }
    }

    private fun loadPersons(ids: Iterable<PersonId>): Map<PersonId, Person> =
        personRepository.findAllById(ids.toSet()).associateBy { it.id }

    private fun draft(
        recipient: Person,
        type: NotificationType,
        title: String,
        message: String,
        link: String,
        event: Event,
    ): NotificationDraft =
        NotificationDraft(
            recipient = recipient,
            type = type,
            title = title,
            message = message,
            link = link,
            actorId = event.actorId,
            createdAt = event.occurredAt,
        )
}

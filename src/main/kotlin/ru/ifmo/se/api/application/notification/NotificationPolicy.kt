package ru.ifmo.se.api.application.notification

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.notification.NotificationType
import ru.ifmo.se.api.domain.person.PersonRole

@Component
class NotificationPolicy {
    fun canReceive(
        role: PersonRole,
        type: NotificationType,
    ): Boolean =
        when (role) {
            PersonRole.CANDIDATE -> type in CANDIDATE_TYPES
            PersonRole.HR -> type in HR_TYPES
            PersonRole.TEAM_LEAD -> type in TEAM_LEAD_TYPES
            PersonRole.DEVELOPER -> type in DEVELOPER_TYPES
            PersonRole.MANAGER, PersonRole.ADMIN -> false
        }

    private companion object {
        private val CANDIDATE_TYPES =
            setOf(
                NotificationType.APPLICATION_STATUS_CHANGED,
                NotificationType.CONTEST_ASSIGNED,
                NotificationType.INTERVIEW_SCHEDULED,
                NotificationType.INTERVIEW_RESCHEDULED,
                NotificationType.INTERVIEW_CANCELLED,
                NotificationType.INTERVIEW_FEEDBACK_PUBLISHED,
                NotificationType.TEAM_ENROLLED,
                NotificationType.TEAM_MEMBER_REMOVED,
            )

        private val HR_TYPES =
            setOf(
                NotificationType.VACANCY_CREATED,
                NotificationType.VACANCY_OPENED,
                NotificationType.VACANCY_UPDATED,
                NotificationType.VACANCY_CLOSED,
                NotificationType.VACANCY_ARCHIVED,
            )

        private val TEAM_LEAD_TYPES =
            setOf(
                NotificationType.INTERVIEW_SCHEDULED,
                NotificationType.INTERVIEW_RESCHEDULED,
                NotificationType.INTERVIEW_CANCELLED,
                NotificationType.INTERVIEW_PARTICIPANT_INVITED,
                NotificationType.INTERVIEW_PARTICIPANT_REMOVED,
                NotificationType.TEAM_MEMBER_ADDED,
                NotificationType.TEAM_MEMBER_REMOVED,
            )

        private val DEVELOPER_TYPES =
            setOf(
                NotificationType.INTERVIEW_RESCHEDULED,
                NotificationType.INTERVIEW_CANCELLED,
                NotificationType.INTERVIEW_PARTICIPANT_INVITED,
                NotificationType.INTERVIEW_PARTICIPANT_REMOVED,
                NotificationType.TEAM_ENROLLED,
                NotificationType.TEAM_MEMBER_ADDED,
                NotificationType.TEAM_MEMBER_TRANSFERRED,
                NotificationType.TEAM_MEMBER_REMOVED,
            )
    }
}

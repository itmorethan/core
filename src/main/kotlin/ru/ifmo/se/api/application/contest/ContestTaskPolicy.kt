package ru.ifmo.se.api.application.contest

import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.Contest
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole

@Component
class ContestTaskPolicy {
    fun checkCanView(
        caller: Person,
        contest: Contest,
        isParticipant: Boolean,
        hasActiveAttempt: Boolean,
    ) {
        if (caller.role == PersonRole.ADMIN) return

        if (caller.role == PersonRole.CANDIDATE) {
            if (!isParticipant) {
                throw AccessDeniedException("Access is denied. You are not a participant of this contest.")
            }
            if (!hasActiveAttempt) {
                throw AccessDeniedException("Access is denied. Tasks can be viewed only while you have an active contest attempt.")
            }
            return
        }

        if (caller.role !in setOf(PersonRole.HR, PersonRole.TEAM_LEAD, PersonRole.MANAGER)) {
            throw AccessDeniedException("Access is denied.")
        }

        if (caller.companyId != contest.companyId) {
            throw AccessDeniedException("Access is denied. You can only view tasks of contests of your own company.")
        }
    }

    fun checkCanModify(
        caller: Person,
        contest: Contest,
    ) {
        if (caller.role == PersonRole.ADMIN) return

        if (caller.role != PersonRole.TEAM_LEAD) {
            throw AccessDeniedException("Access is denied. Only a team lead or administrator may modify contests.")
        }

        if (caller.companyId != contest.companyId) {
            throw AccessDeniedException("Access is denied. You can only modify contests of your own company.")
        }
    }
}

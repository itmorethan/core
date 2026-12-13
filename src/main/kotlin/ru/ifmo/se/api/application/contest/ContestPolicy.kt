package ru.ifmo.se.api.application.contest

import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.Contest
import ru.ifmo.se.api.domain.contest.ContestFilter
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole

@Component
class ContestPolicy {
    fun applyFilterScope(
        caller: Person,
        filter: ContestFilter,
    ): ContestFilter? =
        when (caller.role) {
            PersonRole.ADMIN -> {
                filter
            }

            PersonRole.CANDIDATE -> {
                filter.copy(participantId = caller.id)
            }

            PersonRole.HR, PersonRole.TEAM_LEAD, PersonRole.MANAGER -> {
                val companyId = caller.companyId ?: return null
                filter.copy(companyId = companyId)
            }

            PersonRole.DEVELOPER -> {
                null
            }
        }

    fun checkCanView(
        caller: Person,
        contest: Contest,
        isParticipant: Boolean,
    ) {
        if (caller.role == PersonRole.ADMIN) return

        if (caller.role == PersonRole.CANDIDATE) {
            if (!isParticipant) {
                throw AccessDeniedException("Access is denied. Candidates can view only contests they participate in.")
            }
            return
        }

        if (caller.role !in setOf(PersonRole.HR, PersonRole.TEAM_LEAD, PersonRole.MANAGER)) {
            throw AccessDeniedException("Access is denied.")
        }

        if (caller.companyId != contest.companyId) {
            throw AccessDeniedException("Access is denied. You can only view contests of your own company.")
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

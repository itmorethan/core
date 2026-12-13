package ru.ifmo.se.api.application.contest

import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.ContestAttempt
import ru.ifmo.se.api.domain.organization.CompanyId
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole

@Component
class ContestAttemptPolicy {
    fun checkCanView(
        caller: Person,
        isParticipant: Boolean,
        contestCompanyIds: Set<CompanyId>,
    ) {
        if (caller.role == PersonRole.ADMIN) return

        if (caller.role == PersonRole.CANDIDATE) {
            if (!isParticipant) {
                throw AccessDeniedException("Access is denied. Candidates can view attempts only for contests they participate in.")
            }
            return
        }

        if (caller.role !in setOf(PersonRole.HR, PersonRole.TEAM_LEAD, PersonRole.MANAGER)) {
            throw AccessDeniedException("Access is denied.")
        }

        val companyId = caller.companyId
        if (contestCompanyIds.isNotEmpty() && companyId != null) {
            if (companyId !in contestCompanyIds) {
                throw AccessDeniedException("Access is denied. You can only view attempts for contests of your own company.")
            }
        }
    }

    fun checkCanStart(caller: Person) {
        if (caller.role != PersonRole.CANDIDATE && caller.role != PersonRole.ADMIN) {
            throw AccessDeniedException("Access is denied. Only candidates may start contest attempts.")
        }
    }

    fun checkCanFinish(
        caller: Person,
        attempt: ContestAttempt,
    ) {
        if (caller.role == PersonRole.ADMIN) return

        if (caller.id != attempt.personId) {
            throw AccessDeniedException("Access is denied. You can only finish your own contest attempt.")
        }
    }
}

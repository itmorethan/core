package ru.ifmo.se.api.application.person

import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.organization.Team
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.person.Resume

@Component
class ResumePolicy {
    fun checkCanList(caller: Person) {
        if (caller.role != PersonRole.CANDIDATE) {
            throw AccessDeniedException("Access is denied. Only candidates can list their own resumes.")
        }
    }

    fun checkCanAccess(
        caller: Person,
        resume: Resume,
        teams: List<Team> = emptyList(),
    ) {
        when (caller.role) {
            PersonRole.ADMIN -> return
            PersonRole.CANDIDATE -> if (resume.candidateId == caller.id) return
            PersonRole.HR, PersonRole.MANAGER -> if (caller.companyId != null && teams.any { it.companyId == caller.companyId }) return
            PersonRole.TEAM_LEAD -> if (caller.teamId != null && teams.any { it.id == caller.teamId }) return
            PersonRole.DEVELOPER -> Unit
        }
        throw AccessDeniedException("Access is denied. You do not have permission to access this resume.")
    }

    fun checkCanUpdate(
        caller: Person,
        resume: Resume,
    ) {
        if (caller.role == PersonRole.ADMIN) {
            return
        }
        if (resume.candidateId == caller.id) {
            return
        }
        throw AccessDeniedException("Access is denied. Only the owner or admin can update this resume.")
    }

    fun checkCanDelete(
        caller: Person,
        resume: Resume,
    ) {
        if (caller.role == PersonRole.ADMIN || resume.candidateId == caller.id) {
            return
        }
        throw AccessDeniedException("Access is denied. Only the owner or admin can delete this resume.")
    }
}

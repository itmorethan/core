package ru.ifmo.se.api.application.organization

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.application.common.EventBus
import ru.ifmo.se.api.domain.organization.InvalidTeamMemberException
import ru.ifmo.se.api.domain.organization.TeamId
import ru.ifmo.se.api.domain.organization.TeamLeadCannotBeRemovedException
import ru.ifmo.se.api.domain.organization.TeamMemberAddedEvent
import ru.ifmo.se.api.domain.organization.TeamMemberRemovedEvent
import ru.ifmo.se.api.domain.organization.TeamMemberTransferredEvent
import ru.ifmo.se.api.domain.organization.TeamNotFoundException
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.person.PersonNotFoundException
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class TeamMemberService(
    private val teamRepository: TeamRepository,
    private val personRepository: PersonRepository,
    private val teamMemberPolicy: TeamMemberPolicy,
    private val eventBus: EventBus,
) {
    @ReadOnlyDataAccess
    fun listTeamMembers(
        caller: Person,
        teamId: TeamId,
        role: PersonRole?,
    ): List<Person> {
        val team = teamRepository.findById(teamId) ?: throw TeamNotFoundException()
        teamMemberPolicy.checkCanListMembers(caller, team)

        val members = personRepository.findAllByTeamId(teamId)
        return members
            .filter { role == null || it.role == role }
            .sortedBy { it.name }
    }

    @WriteDataAccess
    @Transactional
    fun addTeamMember(
        caller: Person,
        teamId: TeamId,
        personId: PersonId,
    ): Person {
        val team = teamRepository.findById(teamId) ?: throw TeamNotFoundException()
        teamMemberPolicy.checkCanManageMembers(caller, team)

        val person = personRepository.findById(personId) ?: throw PersonNotFoundException()

        if (person.role == PersonRole.CANDIDATE) {
            throw InvalidTeamMemberException("The person is a candidate, belongs to another company or leads another team.")
        }
        if (person.companyId != null && person.companyId != team.companyId) {
            throw InvalidTeamMemberException("The person is a candidate, belongs to another company or leads another team.")
        }

        val leadTeam = teamRepository.findByTeamleadId(person.id)
        if (leadTeam != null && leadTeam.id != team.id) {
            throw InvalidTeamMemberException("The person is a candidate, belongs to another company or leads another team.")
        }

        val previousTeamId = person.teamId
        val saved = personRepository.save(person.copy(companyId = team.companyId, teamId = team.id))

        if (previousTeamId == null) {
            eventBus.publish(
                TeamMemberAddedEvent(
                    teamId = team.id,
                    teamName = team.name,
                    teamleadId = team.teamleadId,
                    memberId = saved.id,
                    isHire = false,
                    actorId = caller.id,
                ),
            )
        } else if (previousTeamId != team.id) {
            val oldTeam = teamRepository.findById(previousTeamId)
            if (oldTeam != null) {
                eventBus.publish(
                    TeamMemberTransferredEvent(
                        fromTeamId = oldTeam.id,
                        fromTeamName = oldTeam.name,
                        fromTeamleadId = oldTeam.teamleadId,
                        toTeamId = team.id,
                        toTeamName = team.name,
                        toTeamleadId = team.teamleadId,
                        memberId = saved.id,
                        actorId = caller.id,
                    ),
                )
            } else {
                eventBus.publish(
                    TeamMemberAddedEvent(
                        teamId = team.id,
                        teamName = team.name,
                        teamleadId = team.teamleadId,
                        memberId = saved.id,
                        isHire = false,
                        actorId = caller.id,
                    ),
                )
            }
        }

        return saved
    }

    @WriteDataAccess
    @Transactional
    fun removeTeamMember(
        caller: Person,
        teamId: TeamId,
        personId: PersonId,
    ) {
        val team = teamRepository.findById(teamId) ?: throw TeamNotFoundException()
        teamMemberPolicy.checkCanManageMembers(caller, team)

        val person = personRepository.findById(personId) ?: throw PersonNotFoundException()

        if (person.teamId != team.id) {
            throw PersonNotFoundException("Person is not a member of this team.")
        }
        if (team.teamleadId == person.id) {
            throw TeamLeadCannotBeRemovedException()
        }

        personRepository.save(person.copy(teamId = null))
        eventBus.publish(
            TeamMemberRemovedEvent(
                teamId = team.id,
                teamName = team.name,
                teamleadId = team.teamleadId,
                memberId = person.id,
                actorId = caller.id,
            ),
        )
    }
}

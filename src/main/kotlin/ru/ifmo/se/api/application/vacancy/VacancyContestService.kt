package ru.ifmo.se.api.application.vacancy

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.application.common.EventBus
import ru.ifmo.se.api.domain.contest.Contest
import ru.ifmo.se.api.domain.contest.ContestAssignedEvent
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.contest.ContestNotFoundException
import ru.ifmo.se.api.domain.contest.ContestRepository
import ru.ifmo.se.api.domain.organization.TeamNotFoundException
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.vacancy.VacancyContestNotFoundException
import ru.ifmo.se.api.domain.vacancy.VacancyId
import ru.ifmo.se.api.domain.vacancy.VacancyNotFoundException
import ru.ifmo.se.api.domain.vacancy.VacancyRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class VacancyContestService(
    private val vacancyRepository: VacancyRepository,
    private val contestRepository: ContestRepository,
    private val teamRepository: TeamRepository,
    private val applicationRepository: ApplicationRepository,
    private val vacancyContestPolicy: VacancyContestPolicy,
    private val eventBus: EventBus,
) {
    @ReadOnlyDataAccess
    fun listVacancyContests(
        caller: Person?,
        vacancyId: VacancyId,
    ): List<Contest> {
        val vacancy = vacancyRepository.findById(vacancyId) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(vacancy.teamId) ?: throw TeamNotFoundException()
        val hasContestAccess =
            caller?.let {
                applicationRepository.findByCandidateIdAndVacancyId(it.id, vacancyId)?.status?.hasContestAccess
            } ?: false

        vacancyContestPolicy.checkCanListContests(caller, team, hasContestAccess)
        return contestRepository.findByVacancyId(vacancyId)
    }

    @WriteDataAccess
    @Transactional
    fun attachContestToVacancy(
        caller: Person,
        vacancyId: VacancyId,
        contestId: ContestId,
    ) {
        val vacancy = vacancyRepository.findById(vacancyId) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(vacancy.teamId) ?: throw TeamNotFoundException()
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()

        vacancyContestPolicy.checkCanAttachContest(caller, vacancy, team, contest)

        vacancyRepository.attachContest(vacancyId, contestId)

        val applications = applicationRepository.findAllByVacancyId(vacancyId)
        applications
            .filter { it.status.hasContestAccess }
            .forEach { app ->
                if (!contestRepository.isParticipant(contestId, app.candidateId)) {
                    contestRepository.addParticipant(contestId, app.candidateId)
                    eventBus.publish(
                        ContestAssignedEvent(
                            contestId = contest.id,
                            contestName = contest.name,
                            candidateId = app.candidateId,
                            vacancyId = vacancyId,
                            actorId = caller.id,
                        ),
                    )
                }
            }
    }

    @WriteDataAccess
    @Transactional
    fun detachContestFromVacancy(
        caller: Person,
        vacancyId: VacancyId,
        contestId: ContestId,
    ) {
        val vacancy = vacancyRepository.findById(vacancyId) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(vacancy.teamId) ?: throw TeamNotFoundException()
        contestRepository.findById(contestId) ?: throw ContestNotFoundException()

        if (!vacancyRepository.isContestAttached(vacancyId, contestId)) {
            throw VacancyContestNotFoundException()
        }

        vacancyContestPolicy.checkCanDetachContest(caller, team)
        vacancyRepository.detachContest(vacancyId, contestId)
    }
}

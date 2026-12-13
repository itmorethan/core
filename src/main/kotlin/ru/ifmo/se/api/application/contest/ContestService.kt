package ru.ifmo.se.api.application.contest

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.contest.Contest
import ru.ifmo.se.api.domain.contest.ContestBadRequestException
import ru.ifmo.se.api.domain.contest.ContestFilter
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.contest.ContestNotFoundException
import ru.ifmo.se.api.domain.contest.ContestRepository
import ru.ifmo.se.api.domain.organization.CompanyNotFoundException
import ru.ifmo.se.api.domain.organization.CompanyRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class ContestService(
    private val contestRepository: ContestRepository,
    private val companyRepository: CompanyRepository,
    private val contestPolicy: ContestPolicy,
) {
    @ReadOnlyDataAccess
    fun getContests(
        caller: Person,
        pageQuery: PageQuery,
        filter: ContestFilter,
    ): PageResult<Contest> {
        val scopedFilter =
            contestPolicy.applyFilterScope(caller, filter) ?: return PageResult.empty(pageQuery.pageNumber)
        return contestRepository.findAll(scopedFilter, pageQuery)
    }

    @ReadOnlyDataAccess
    fun getContest(
        caller: Person,
        contestId: ContestId,
    ): Contest {
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        val isParticipant = contestRepository.isParticipant(contestId, caller.id)
        contestPolicy.checkCanView(caller, contest, isParticipant)
        return contest
    }

    @WriteDataAccess
    @Transactional
    fun createContest(
        caller: Person,
        command: CreateContestCommand,
    ): Contest {
        val companyId =
            if (caller.role == PersonRole.ADMIN) {
                command.companyId ?: throw ContestBadRequestException("companyId is required for administrators.")
            } else {
                caller.companyId ?: throw ContestBadRequestException("User has no company assigned.")
            }

        companyRepository.findById(companyId) ?: throw CompanyNotFoundException()

        val contest =
            Contest(
                id = ContestId.generate(),
                companyId = companyId,
                name = command.name,
                duration = command.duration,
                maxAttempts = command.maxAttempts,
            )
        return contestRepository.save(contest)
    }

    @WriteDataAccess
    @Transactional
    fun updateContest(
        caller: Person,
        contestId: ContestId,
        command: UpdateContestCommand,
    ): Contest {
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        contestPolicy.checkCanModify(caller, contest)

        val updated =
            contest.copy(
                name = command.name,
                duration = command.duration,
                maxAttempts = command.maxAttempts,
            )
        return contestRepository.save(updated)
    }

    @WriteDataAccess
    @Transactional
    fun deleteContest(
        caller: Person,
        contestId: ContestId,
    ) {
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        contestPolicy.checkCanModify(caller, contest)

        contestRepository.delete(contestId)
    }
}

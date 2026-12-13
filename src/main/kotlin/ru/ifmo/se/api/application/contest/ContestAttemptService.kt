package ru.ifmo.se.api.application.contest

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.contest.CandidateNotParticipantException
import ru.ifmo.se.api.domain.contest.ContestActiveAttemptAlreadyExistsException
import ru.ifmo.se.api.domain.contest.ContestAttempt
import ru.ifmo.se.api.domain.contest.ContestAttemptAlreadyFinishedException
import ru.ifmo.se.api.domain.contest.ContestAttemptId
import ru.ifmo.se.api.domain.contest.ContestAttemptNotFoundException
import ru.ifmo.se.api.domain.contest.ContestAttemptRepository
import ru.ifmo.se.api.domain.contest.ContestAttemptsExhaustedException
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.contest.ContestNotFoundException
import ru.ifmo.se.api.domain.contest.ContestRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

@Service
class ContestAttemptService(
    private val contestRepository: ContestRepository,
    private val contestAttemptRepository: ContestAttemptRepository,
    private val contestAttemptPolicy: ContestAttemptPolicy,
) {
    @ReadOnlyDataAccess
    fun listAttempts(
        caller: Person,
        contestId: ContestId,
        personId: PersonId?,
    ): List<ContestAttempt> {
        contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        val isParticipant = contestRepository.isParticipant(contestId, caller.id)
        val companyIds = contestRepository.findCompanyIdsByContestId(contestId)
        contestAttemptPolicy.checkCanView(caller, isParticipant, companyIds)

        return when {
            caller.role == PersonRole.CANDIDATE -> {
                contestAttemptRepository.findAllByContestIdAndPersonId(contestId, caller.id)
            }

            personId != null -> {
                contestAttemptRepository.findAllByContestIdAndPersonId(contestId, personId)
            }

            else -> {
                contestAttemptRepository.findAllByContestId(contestId)
            }
        }
    }

    @WriteDataAccess
    @Transactional
    fun startAttempt(
        caller: Person,
        contestId: ContestId,
    ): ContestAttempt {
        contestAttemptPolicy.checkCanStart(caller)

        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        if (caller.role == PersonRole.CANDIDATE && !contestRepository.isParticipant(contestId, caller.id)) {
            throw CandidateNotParticipantException()
        }

        val now = Instant.now()
        if (contestAttemptRepository.findActive(contestId, caller.id, now) != null) {
            throw ContestActiveAttemptAlreadyExistsException()
        }

        val existingCount = contestAttemptRepository.countByContestIdAndPersonId(contestId, caller.id)
        if (existingCount >= contest.maxAttempts) {
            throw ContestAttemptsExhaustedException()
        }

        val attempt =
            ContestAttempt(
                id = ContestAttemptId.generate(),
                contestId = contestId,
                personId = caller.id,
                attemptNumber = existingCount + 1,
                startedAt = now,
                expiresAt = now.plus(contest.duration),
                finishedAt = null,
            )
        return contestAttemptRepository.save(attempt)
    }

    @WriteDataAccess
    @Transactional
    fun finishAttempt(
        caller: Person,
        contestId: ContestId,
        attemptId: ContestAttemptId,
    ): ContestAttempt {
        contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        val attempt = contestAttemptRepository.findById(attemptId) ?: throw ContestAttemptNotFoundException()
        if (attempt.contestId != contestId) {
            throw ContestAttemptNotFoundException()
        }

        contestAttemptPolicy.checkCanFinish(caller, attempt)

        val now = Instant.now()
        if (!attempt.isActive(now)) {
            throw ContestAttemptAlreadyFinishedException()
        }

        return contestAttemptRepository.save(attempt.copy(finishedAt = now))
    }
}

package ru.ifmo.se.api.application.person

import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import ru.ifmo.se.api.application.common.inTransaction
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.common.map
import ru.ifmo.se.api.domain.organization.Team
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.Resume
import ru.ifmo.se.api.domain.person.ResumeId
import ru.ifmo.se.api.domain.person.ResumeInUseException
import ru.ifmo.se.api.domain.person.ResumeLockedException
import ru.ifmo.se.api.domain.person.ResumeNotFoundException
import ru.ifmo.se.api.domain.person.ResumeRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.vacancy.VacancyRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

@Service
class ResumeService(
    private val resumeRepository: ResumeRepository,
    private val resumeStorage: ResumeStorage,
    private val resumePolicy: ResumePolicy,
    private val applicationRepository: ApplicationRepository,
    private val vacancyRepository: VacancyRepository,
    private val teamRepository: TeamRepository,
    private val transactionTemplate: TransactionTemplate,
) {
    @WriteDataAccess
    fun uploadResume(
        currentPerson: Person,
        command: UploadResumeCommand,
    ): Resume {
        val s3key = resumeStorage.store(command.filename, command.bytes)
        return resumeRepository.save(
            Resume(
                id = ResumeId.generate(),
                candidateId = currentPerson.id,
                s3key = s3key,
                filename = command.filename,
                createdAt = Instant.now(),
            ),
        )
    }

    @WriteDataAccess
    fun updateResume(
        currentPerson: Person,
        resumeId: ResumeId,
        command: UploadResumeCommand,
    ): Resume {
        validateResumeUpdatable(currentPerson, resumeId)
        val newS3Key = resumeStorage.store(command.filename, command.bytes)

        return transactionTemplate.inTransaction {
            val resume = validateResumeUpdatable(currentPerson, resumeId)
            resumeRepository.save(
                resume.copy(
                    s3key = newS3Key,
                    filename = command.filename,
                ),
            )
        }
    }

    private fun validateResumeUpdatable(
        currentPerson: Person,
        resumeId: ResumeId,
    ): Resume {
        val resume = findLiveResume(resumeId)
        resumePolicy.checkCanUpdate(currentPerson, resume)

        val applications = applicationRepository.findAllByResumeId(resumeId)
        if (applications.any { app -> app.status.locksDocuments }) {
            throw ResumeLockedException()
        }
        return resume
    }

    @WriteDataAccess
    fun deleteResume(
        currentPerson: Person,
        resumeId: ResumeId,
    ) {
        transactionTemplate.inTransaction {
            val resume = findLiveResume(resumeId)
            resumePolicy.checkCanDelete(currentPerson, resume)

            val applications = applicationRepository.findAllByResumeId(resumeId)
            when {
                applications.any { it.status.isActive } -> throw ResumeInUseException()
                applications.isEmpty() -> resumeRepository.delete(resume)
                else -> resumeRepository.save(resume.copy(archivedAt = Instant.now()))
            }
        }
    }

    private fun findLiveResume(resumeId: ResumeId): Resume =
        resumeRepository.findById(resumeId)?.takeUnless { it.isArchived } ?: throw ResumeNotFoundException()

    @ReadOnlyDataAccess
    fun listResumes(
        currentPerson: Person,
        pageQuery: PageQuery,
    ): PageResult<ResumeOverview> {
        resumePolicy.checkCanList(currentPerson)
        val page = resumeRepository.findActiveByCandidateId(currentPerson.id, pageQuery)
        val activeCounts = applicationRepository.countActiveByResumeIds(page.items.map { it.id })
        return page.map { ResumeOverview(it, activeCounts[it.id] ?: 0) }
    }

    @ReadOnlyDataAccess
    fun getResume(
        currentPerson: Person,
        resumeId: ResumeId,
    ): Resume {
        val resume = resumeRepository.findById(resumeId) ?: throw ResumeNotFoundException()
        resumePolicy.checkCanAccess(currentPerson, resume, findApplicationTeams(resume.id))
        return resume
    }

    @ReadOnlyDataAccess
    fun downloadResume(
        currentPerson: Person,
        resumeId: ResumeId,
    ): Pair<Resume, ByteArray> {
        val resume = resumeRepository.findById(resumeId) ?: throw ResumeNotFoundException()
        resumePolicy.checkCanAccess(currentPerson, resume, findApplicationTeams(resume.id))
        val bytes = resumeStorage.load(resume.s3key)
        return resume to bytes
    }

    private fun findApplicationTeams(resumeId: ResumeId): List<Team> {
        val vacancyIds = applicationRepository.findAllByResumeId(resumeId).map { it.vacancyId }
        if (vacancyIds.isEmpty()) return emptyList()
        val teamIds = vacancyRepository.findAllById(vacancyIds).map { it.teamId }
        if (teamIds.isEmpty()) return emptyList()
        return teamRepository.findAllById(teamIds)
    }
}

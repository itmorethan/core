package ru.ifmo.se.api.application.person

import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import ru.ifmo.se.api.application.common.inTransaction
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.organization.Team
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.Resume
import ru.ifmo.se.api.domain.person.ResumeId
import ru.ifmo.se.api.domain.person.ResumeLockedException
import ru.ifmo.se.api.domain.person.ResumeNotFoundException
import ru.ifmo.se.api.domain.person.ResumeRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationStatus
import ru.ifmo.se.api.domain.vacancy.VacancyRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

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
        val resume = resumeRepository.findById(resumeId) ?: throw ResumeNotFoundException()
        resumePolicy.checkCanUpdate(currentPerson, resume)

        val applications = applicationRepository.findAllByResumeId(resumeId)
        if (applications.any { app -> app.status != ApplicationStatus.NEW }) {
            throw ResumeLockedException()
        }
        return resume
    }

    @ReadOnlyDataAccess
    fun listResumes(
        currentPerson: Person,
        pageQuery: PageQuery,
    ): PageResult<Resume> {
        resumePolicy.checkCanList(currentPerson)
        return resumeRepository.findAllByCandidateId(currentPerson.id, pageQuery)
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

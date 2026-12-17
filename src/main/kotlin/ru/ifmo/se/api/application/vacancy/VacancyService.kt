package ru.ifmo.se.api.application.vacancy

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.application.common.EmailService
import ru.ifmo.se.api.application.common.EventBus
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.organization.CompanyNotFoundException
import ru.ifmo.se.api.domain.organization.CompanyRepository
import ru.ifmo.se.api.domain.organization.TeamNotFoundException
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.SkillId
import ru.ifmo.se.api.domain.person.SkillRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationStatus
import ru.ifmo.se.api.domain.recruitment.ApplicationStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.Vacancy
import ru.ifmo.se.api.domain.vacancy.VacancyBadRequestException
import ru.ifmo.se.api.domain.vacancy.VacancyCreatedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyFilter
import ru.ifmo.se.api.domain.vacancy.VacancyId
import ru.ifmo.se.api.domain.vacancy.VacancyNotFoundException
import ru.ifmo.se.api.domain.vacancy.VacancyRepository
import ru.ifmo.se.api.domain.vacancy.VacancyStatus
import ru.ifmo.se.api.domain.vacancy.VacancyStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.VacancySummary
import ru.ifmo.se.api.domain.vacancy.VacancyUpdatedEvent
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

@Service
class VacancyService(
    private val vacancyRepository: VacancyRepository,
    private val teamRepository: TeamRepository,
    private val companyRepository: CompanyRepository,
    private val skillRepository: SkillRepository,
    private val applicationRepository: ApplicationRepository,
    private val personRepository: PersonRepository,
    private val emailService: EmailService,
    private val vacancyPolicy: VacancyPolicy,
    private val eventBus: EventBus,
) {
    @ReadOnlyDataAccess
    fun listVacancies(
        caller: Person?,
        filter: VacancyFilter,
        pageQuery: PageQuery,
    ): PageResult<VacancySummary> {
        val scopedFilter =
            vacancyPolicy.applyFilterScope(caller, filter) ?: return PageResult.empty(pageQuery.pageNumber)
        return vacancyRepository.findAllSummaries(scopedFilter, pageQuery)
    }

    @ReadOnlyDataAccess
    fun getVacancy(
        caller: Person?,
        id: VacancyId,
    ): VacancyDetails {
        val vacancy = vacancyRepository.findById(id) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(vacancy.teamId) ?: throw TeamNotFoundException()
        vacancyPolicy.checkCanView(caller, vacancy, team)
        return assembleDetails(vacancy)
    }

    @WriteDataAccess
    @Transactional
    fun createVacancy(
        caller: Person,
        command: CreateVacancyCommand,
    ): VacancyDetails {
        vacancyPolicy.checkCanCreate(caller)
        val teamId = caller.teamId ?: throw VacancyBadRequestException("Team lead does not belong to any team.")
        val team = teamRepository.findById(teamId) ?: throw TeamNotFoundException()
        val company = companyRepository.findById(team.companyId) ?: throw CompanyNotFoundException()

        validateSkillIds(command.skillIds)
        validateSalaryRange(command.salaryFrom, command.salaryTo)
        validateExperienceRange(command.experienceFrom, command.experienceTo)

        val vacancy =
            Vacancy(
                id = VacancyId.generate(),
                title = command.title.trim(),
                summary = command.summary?.trim()?.takeIf { it.isNotBlank() },
                description = command.description.trim(),
                teamId = teamId,
                city = command.city?.trim()?.takeIf { it.isNotBlank() },
                status = VacancyStatus.DRAFT,
                salaryFrom = command.salaryFrom,
                salaryTo = command.salaryTo,
                experienceFrom = command.experienceFrom,
                experienceTo = command.experienceTo,
                skillIds = command.skillIds,
                createdAt = Instant.now(),
                closedAt = null,
            )

        val saved = vacancyRepository.save(vacancy)
        eventBus.publish(
            VacancyCreatedEvent(
                vacancyId = saved.id,
                vacancyTitle = saved.title,
                companyId = team.companyId,
                teamId = team.id,
                actorId = caller.id,
            ),
        )
        val skills = skillRepository.findAllById(command.skillIds)
        return VacancyDetails(vacancy = saved, team = team, company = company, skills = skills)
    }

    @WriteDataAccess
    @Transactional
    fun updateVacancy(
        caller: Person,
        id: VacancyId,
        command: UpdateVacancyCommand,
    ): VacancyDetails {
        val existing = vacancyRepository.findById(id) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(existing.teamId) ?: throw TeamNotFoundException()
        vacancyPolicy.checkCanEdit(caller, existing, team)

        validateSkillIds(command.skillIds)
        validateSalaryRange(command.salaryFrom, command.salaryTo)
        validateExperienceRange(command.experienceFrom, command.experienceTo)

        val updated =
            existing.copy(
                title = command.title.trim(),
                summary = command.summary?.trim()?.takeIf { it.isNotBlank() },
                description = command.description.trim(),
                city = command.city?.trim()?.takeIf { it.isNotBlank() },
                salaryFrom = command.salaryFrom,
                salaryTo = command.salaryTo,
                experienceFrom = command.experienceFrom,
                experienceTo = command.experienceTo,
                skillIds = command.skillIds,
            )

        val saved = vacancyRepository.save(updated)
        eventBus.publish(
            VacancyUpdatedEvent(
                vacancyId = saved.id,
                vacancyTitle = saved.title,
                companyId = team.companyId,
                teamId = team.id,
                actorId = caller.id,
            ),
        )
        return assembleDetails(saved)
    }

    @WriteDataAccess
    @Transactional
    fun deleteVacancy(
        caller: Person,
        id: VacancyId,
    ) {
        val existing = vacancyRepository.findById(id) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(existing.teamId) ?: throw TeamNotFoundException()
        vacancyPolicy.checkCanDelete(caller, existing, team)

        vacancyRepository.delete(id)
    }

    @WriteDataAccess
    @Transactional
    fun updateStatus(
        caller: Person,
        id: VacancyId,
        command: UpdateVacancyStatusCommand,
    ): VacancyStatusResultDto {
        val existing = vacancyRepository.findById(id) ?: throw VacancyNotFoundException()
        val team = teamRepository.findById(existing.teamId) ?: throw TeamNotFoundException()

        vacancyPolicy.checkCanChangeStatus(caller, existing, team, command.status)

        return when (command.status) {
            VacancyStatus.OPEN -> {
                val saved = vacancyRepository.save(existing.copy(status = VacancyStatus.OPEN))
                eventBus.publish(
                    VacancyStatusChangedEvent(
                        vacancyId = saved.id,
                        vacancyTitle = saved.title,
                        companyId = team.companyId,
                        teamId = team.id,
                        oldStatus = existing.status,
                        newStatus = VacancyStatus.OPEN,
                        actorId = caller.id,
                    ),
                )
                VacancyStatusResultDto(details = assembleDetails(saved), rejectedApplicationIds = emptyList())
            }

            VacancyStatus.CLOSED -> {
                val now = Instant.now()
                val saved = vacancyRepository.save(existing.copy(status = VacancyStatus.CLOSED, closedAt = now))
                eventBus.publish(
                    VacancyStatusChangedEvent(
                        vacancyId = saved.id,
                        vacancyTitle = saved.title,
                        companyId = team.companyId,
                        teamId = team.id,
                        oldStatus = existing.status,
                        newStatus = VacancyStatus.CLOSED,
                        actorId = caller.id,
                    ),
                )
                val applications = applicationRepository.findAllByVacancyId(id)
                val appsToReject =
                    applications.filter {
                        it.status != ApplicationStatus.OFFER && it.status != ApplicationStatus.REJECTED
                    }

                if (appsToReject.isNotEmpty()) {
                    appsToReject.forEach { app ->
                        applicationRepository.save(app.copy(status = ApplicationStatus.REJECTED))
                        eventBus.publish(
                            ApplicationStatusChangedEvent(
                                applicationId = app.id,
                                candidateId = app.candidateId,
                                vacancyId = existing.id,
                                vacancyTitle = existing.title,
                                oldStatus = app.status,
                                newStatus = ApplicationStatus.REJECTED,
                                actorId = caller.id,
                            ),
                        )
                    }
                    val candidatesById =
                        personRepository.findAllById(appsToReject.map { it.candidateId }).associateBy { it.id }
                    appsToReject.forEach { app ->
                        candidatesById[app.candidateId]?.let { candidate ->
                            runCatching {
                                emailService.sendApplicationRejection(candidate.email, existing.title)
                            }
                        }
                    }
                }

                val rejectedAppIds = appsToReject.map { it.id }
                VacancyStatusResultDto(details = assembleDetails(saved), rejectedApplicationIds = rejectedAppIds)
            }

            else -> {
                throw VacancyBadRequestException("Unsupported status transition.")
            }
        }
    }

    private fun assembleDetails(vacancy: Vacancy): VacancyDetails {
        val team = teamRepository.findById(vacancy.teamId) ?: throw TeamNotFoundException()
        val company = companyRepository.findById(team.companyId) ?: throw CompanyNotFoundException()
        val skills = skillRepository.findAllById(vacancy.skillIds)
        return VacancyDetails(vacancy = vacancy, team = team, company = company, skills = skills)
    }

    private fun validateSkillIds(skillIds: List<SkillId>) {
        if (skillIds.isEmpty()) return
        val existingSkillIds = skillRepository.findAllById(skillIds).map { it.id }.toSet()
        val missingSkillId = skillIds.firstOrNull { it !in existingSkillIds }
        if (missingSkillId != null) {
            throw VacancyBadRequestException("Skill with id ${missingSkillId.value} does not exist.")
        }
    }

    private fun validateSalaryRange(
        salaryFrom: Int?,
        salaryTo: Int?,
    ) {
        if (salaryFrom != null && salaryTo != null && salaryFrom > salaryTo) {
            throw VacancyBadRequestException("The lower salary bound must not exceed the upper one.")
        }
    }

    private fun validateExperienceRange(
        experienceFrom: Int?,
        experienceTo: Int?,
    ) {
        if (experienceFrom != null && experienceTo != null && experienceFrom > experienceTo) {
            throw VacancyBadRequestException("The lower experience bound must not exceed the upper one.")
        }
    }
}

package ru.ifmo.se.api.application.recruitment

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.application.common.EventBus
import ru.ifmo.se.api.application.vacancy.UpdateVacancyStatusCommand
import ru.ifmo.se.api.application.vacancy.VacancyService
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.common.map
import ru.ifmo.se.api.domain.contest.ContestAssignedEvent
import ru.ifmo.se.api.domain.contest.ContestRepository
import ru.ifmo.se.api.domain.organization.TeamMemberAddedEvent
import ru.ifmo.se.api.domain.organization.TeamNotFoundException
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Form
import ru.ifmo.se.api.domain.person.FormId
import ru.ifmo.se.api.domain.person.FormNotFoundException
import ru.ifmo.se.api.domain.person.FormRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonNotFoundException
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.person.ResumeNotFoundException
import ru.ifmo.se.api.domain.person.ResumeRepository
import ru.ifmo.se.api.domain.recruitment.Application
import ru.ifmo.se.api.domain.recruitment.ApplicationBadRequestException
import ru.ifmo.se.api.domain.recruitment.ApplicationFilter
import ru.ifmo.se.api.domain.recruitment.ApplicationId
import ru.ifmo.se.api.domain.recruitment.ApplicationNoOfferException
import ru.ifmo.se.api.domain.recruitment.ApplicationNotFoundException
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationStatus
import ru.ifmo.se.api.domain.recruitment.ApplicationStatusChangedEvent
import ru.ifmo.se.api.domain.recruitment.CandidateAlreadyEmployedException
import ru.ifmo.se.api.domain.recruitment.VacancyNotOpenException
import ru.ifmo.se.api.domain.vacancy.VacancyNotFoundException
import ru.ifmo.se.api.domain.vacancy.VacancyRepository
import ru.ifmo.se.api.domain.vacancy.VacancyStatus
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

@Service
class ApplicationService(
    private val applicationRepository: ApplicationRepository,
    private val vacancyRepository: VacancyRepository,
    private val contestRepository: ContestRepository,
    private val teamRepository: TeamRepository,
    private val resumeRepository: ResumeRepository,
    private val formRepository: FormRepository,
    private val personRepository: PersonRepository,
    private val applicationPolicy: ApplicationPolicy,
    private val vacancyService: VacancyService,
    private val eventBus: EventBus,
) {
    @WriteDataAccess
    @Transactional
    fun createApplication(
        currentPerson: Person,
        command: CreateApplicationCommand,
    ): ApplicationDetails {
        applicationPolicy.checkCanCreate(currentPerson)

        val vacancy =
            vacancyRepository.findById(command.vacancyId)
                ?: throw VacancyNotFoundException()

        if (vacancy.status != VacancyStatus.OPEN) {
            throw ApplicationBadRequestException("Cannot apply to a vacancy that is not OPEN.")
        }

        val resume =
            resumeRepository
                .findById(command.resumeId)
                ?.takeIf { it.candidateId == currentPerson.id && !it.isArchived }
                ?: throw ResumeNotFoundException()

        val formId =
            when {
                command.formId != null -> {
                    val form =
                        formRepository
                            .findById(command.formId)
                            ?.takeIf { it.candidateId == currentPerson.id && !it.isArchived }
                            ?: throw FormNotFoundException()
                    form.id
                }

                command.inlineForm != null -> {
                    val newForm =
                        Form(
                            id = FormId.generate(),
                            candidateId = currentPerson.id,
                            name =
                                command.inlineForm.name
                                    ?.trim()
                                    ?.takeIf { it.isNotEmpty() },
                            university = command.inlineForm.university,
                            motivation = command.inlineForm.motivation,
                            petProjects = command.inlineForm.petProjects,
                            jobExp = command.inlineForm.jobExp,
                            workFormat = command.inlineForm.workFormat,
                            skillIds = command.inlineForm.skillIds,
                            createdAt = Instant.now(),
                        )
                    formRepository.save(newForm).id
                }

                else -> {
                    throw ApplicationBadRequestException("Either formId or inlineForm must be provided.")
                }
            }

        val application =
            Application(
                id = ApplicationId.generate(),
                candidateId = currentPerson.id,
                vacancyId = command.vacancyId,
                resumeId = resume.id,
                formId = formId,
                status = ApplicationStatus.NEW,
            )

        val saved = applicationRepository.save(application)
        return assembleDetails(saved)
    }

    @ReadOnlyDataAccess
    fun getApplications(
        currentPerson: Person,
        pageQuery: PageQuery,
        filter: ApplicationFilter,
    ): PageResult<ApplicationDetails> {
        val effectiveFilter =
            applicationPolicy.applyFilterScope(currentPerson, filter)
                ?: return PageResult.empty(pageQuery.pageNumber)

        val paged = applicationRepository.findAll(effectiveFilter, pageQuery)
        return paged.map { assembleDetails(it) }
    }

    @ReadOnlyDataAccess
    fun getApplication(
        currentPerson: Person,
        applicationId: ApplicationId,
    ): ApplicationDetails {
        val application =
            applicationRepository.findById(applicationId)
                ?: throw ApplicationNotFoundException()

        val vacancy =
            vacancyRepository.findById(application.vacancyId)
                ?: throw VacancyNotFoundException()

        val team =
            teamRepository.findById(vacancy.teamId)
                ?: throw TeamNotFoundException()

        applicationPolicy.checkCanView(currentPerson, application, vacancy, team)

        return assembleDetails(application)
    }

    @WriteDataAccess
    @Transactional
    fun updateStatus(
        currentPerson: Person,
        applicationId: ApplicationId,
        command: UpdateApplicationStatusCommand,
    ) {
        val application =
            applicationRepository.findById(applicationId)
                ?: throw ApplicationNotFoundException()

        val vacancy =
            vacancyRepository.findById(application.vacancyId)
                ?: throw VacancyNotFoundException()

        val team =
            teamRepository.findById(vacancy.teamId)
                ?: throw TeamNotFoundException()

        applicationPolicy.checkCanUpdateStatus(currentPerson, vacancy, team)

        val updated = application.copy(status = command.status)
        applicationRepository.save(updated)
        if (application.status != command.status) {
            eventBus.publish(
                ApplicationStatusChangedEvent(
                    applicationId = application.id,
                    candidateId = application.candidateId,
                    vacancyId = application.vacancyId,
                    vacancyTitle = vacancy.title,
                    oldStatus = application.status,
                    newStatus = command.status,
                    actorId = currentPerson.id,
                ),
            )
        }
        if (command.status == ApplicationStatus.CONTEST) {
            contestRepository.findByVacancyId(application.vacancyId).forEach { contest ->
                if (!contestRepository.isParticipant(contest.id, application.candidateId)) {
                    contestRepository.addParticipant(contest.id, application.candidateId)
                    eventBus.publish(
                        ContestAssignedEvent(
                            contestId = contest.id,
                            contestName = contest.name,
                            candidateId = application.candidateId,
                            vacancyId = application.vacancyId,
                            actorId = currentPerson.id,
                        ),
                    )
                }
            }
        }
    }

    @WriteDataAccess
    @Transactional
    fun hireCandidate(
        currentPerson: Person,
        command: HireCandidateCommand,
    ): Person {
        val application =
            applicationRepository.findById(command.applicationId)
                ?: throw ApplicationNotFoundException()

        val vacancy =
            vacancyRepository.findById(application.vacancyId)
                ?: throw VacancyNotFoundException()

        val team =
            teamRepository.findById(vacancy.teamId)
                ?: throw TeamNotFoundException()

        applicationPolicy.checkCanHire(currentPerson, vacancy, team)

        if (application.status != ApplicationStatus.OFFER) {
            throw ApplicationNoOfferException()
        }

        if (vacancy.status != VacancyStatus.OPEN) {
            throw VacancyNotOpenException()
        }

        val candidate =
            personRepository.findById(application.candidateId)
                ?: throw PersonNotFoundException()

        if (candidate.role == PersonRole.DEVELOPER || candidate.teamId != null) {
            throw CandidateAlreadyEmployedException()
        }

        val updatedCandidate =
            candidate.copy(
                role = PersonRole.DEVELOPER,
                companyId = team.companyId,
                teamId = team.id,
            )
        val saved = personRepository.save(updatedCandidate)
        eventBus.publish(
            TeamMemberAddedEvent(
                teamId = team.id,
                teamName = team.name,
                teamleadId = team.teamleadId,
                memberId = saved.id,
                isHire = true,
                actorId = currentPerson.id,
            ),
        )

        if (command.closeVacancy) {
            vacancyService.updateStatus(
                currentPerson,
                vacancy.id,
                UpdateVacancyStatusCommand(VacancyStatus.CLOSED),
            )
        }

        return saved
    }

    private fun assembleDetails(application: Application): ApplicationDetails {
        val resume =
            resumeRepository.findById(application.resumeId)
                ?: throw ResumeNotFoundException()
        val form =
            formRepository.findById(application.formId)
                ?: throw FormNotFoundException()
        val contestResults = applicationRepository.findContestResults(application.vacancyId, application.candidateId)

        return ApplicationDetails(
            application = application,
            resume = resume,
            form = form,
            contestResults = contestResults,
        )
    }
}

package ru.ifmo.se.api.application.interview

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.application.common.EmailService
import ru.ifmo.se.api.application.common.EventBus
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.common.map
import ru.ifmo.se.api.domain.interview.Interview
import ru.ifmo.se.api.domain.interview.InterviewBadRequestException
import ru.ifmo.se.api.domain.interview.InterviewFeedbackRepository
import ru.ifmo.se.api.domain.interview.InterviewFilter
import ru.ifmo.se.api.domain.interview.InterviewId
import ru.ifmo.se.api.domain.interview.InterviewNotFoundException
import ru.ifmo.se.api.domain.interview.InterviewRepository
import ru.ifmo.se.api.domain.interview.InterviewScheduledEvent
import ru.ifmo.se.api.domain.interview.InterviewStatus
import ru.ifmo.se.api.domain.organization.TeamNotFoundException
import ru.ifmo.se.api.domain.organization.TeamRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonNotFoundException
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.recruitment.ApplicationId
import ru.ifmo.se.api.domain.recruitment.ApplicationNotFoundException
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationStatus
import ru.ifmo.se.api.domain.recruitment.ApplicationStatusChangedEvent
import ru.ifmo.se.api.domain.vacancy.VacancyNotFoundException
import ru.ifmo.se.api.domain.vacancy.VacancyRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

@Service
class InterviewService(
    private val interviewRepository: InterviewRepository,
    private val interviewFeedbackRepository: InterviewFeedbackRepository,
    private val applicationRepository: ApplicationRepository,
    private val vacancyRepository: VacancyRepository,
    private val teamRepository: TeamRepository,
    private val personRepository: PersonRepository,
    private val interviewPolicy: InterviewPolicy,
    private val emailService: EmailService,
    private val eventBus: EventBus,
) {
    @WriteDataAccess
    @Transactional
    fun scheduleInterview(
        currentPerson: Person,
        command: ScheduleInterviewCommand,
    ): InterviewDetails {
        val application =
            applicationRepository.findById(command.applicationId)
                ?: throw ApplicationNotFoundException()

        val vacancy =
            vacancyRepository.findById(application.vacancyId)
                ?: throw VacancyNotFoundException()

        val team =
            teamRepository.findById(vacancy.teamId)
                ?: throw TeamNotFoundException()

        interviewPolicy.checkCanSchedule(currentPerson, vacancy, team)

        if (!command.scheduledStart.isAfter(Instant.now())) {
            throw InterviewBadRequestException("scheduledStart must be in the future.")
        }
        if (!command.scheduledEnd.isAfter(command.scheduledStart)) {
            throw InterviewBadRequestException("scheduledEnd must be later than scheduledStart.")
        }

        if (application.status.isScreening ||
            application.status == ApplicationStatus.REJECTED ||
            application.status == ApplicationStatus.OFFER
        ) {
            throw InterviewBadRequestException("The application has not passed the screening or is already finalized.")
        }

        val previousStatus = application.status
        interviewRepository.scheduleInterview(
            applicationId = command.applicationId,
            scheduledStart = command.scheduledStart,
            scheduledEnd = command.scheduledEnd,
        )

        val interview =
            interviewRepository.findLatestScheduled(
                candidateId = application.candidateId,
                vacancyId = application.vacancyId,
                scheduledStart = command.scheduledStart,
            ) ?: throw InterviewNotFoundException("Failed to retrieve the scheduled interview.")

        eventBus.publish(
            InterviewScheduledEvent(
                interviewId = interview.id,
                applicationId = application.id,
                candidateId = application.candidateId,
                teamleadId = interview.teamleadId,
                vacancyId = application.vacancyId,
                vacancyTitle = vacancy.title,
                scheduledStart = interview.scheduledStart,
                scheduledEnd = interview.scheduledEnd,
                actorId = currentPerson.id,
            ),
        )
        if (previousStatus != ApplicationStatus.INTERVIEW) {
            eventBus.publish(
                ApplicationStatusChangedEvent(
                    applicationId = application.id,
                    candidateId = application.candidateId,
                    vacancyId = application.vacancyId,
                    vacancyTitle = vacancy.title,
                    oldStatus = previousStatus,
                    newStatus = ApplicationStatus.INTERVIEW,
                    actorId = currentPerson.id,
                ),
            )
        }

        val candidate =
            personRepository.findById(application.candidateId)
                ?: throw PersonNotFoundException()

        emailService.sendInterviewInvitation(
            toEmail = candidate.email,
            interviewId = interview.id.value,
            scheduledStart = interview.scheduledStart,
        )

        val teamlead =
            personRepository.findById(interview.teamleadId)
                ?: currentPerson

        return InterviewDetails(
            interview = interview,
            applicationId = application.id,
            candidate = candidate,
            teamlead = teamlead,
            vacancy = vacancy,
            feedback = null,
        )
    }

    @ReadOnlyDataAccess
    fun getInterviews(
        currentPerson: Person,
        pageQuery: PageQuery,
        filter: InterviewFilter,
    ): PageResult<InterviewDetails> {
        val scopedFilter =
            interviewPolicy.applyFilterScope(currentPerson, filter)
                ?: return PageResult.empty(pageQuery.pageNumber)

        val paged = interviewRepository.findAll(scopedFilter, pageQuery)
        return paged.map { interview -> assembleDetails(currentPerson, interview) }
    }

    @ReadOnlyDataAccess
    fun getInterview(
        currentPerson: Person,
        interviewId: InterviewId,
    ): InterviewDetails {
        val interview =
            interviewRepository.findById(interviewId)
                ?: throw InterviewNotFoundException()

        val vacancy =
            vacancyRepository.findById(interview.vacancyId)
                ?: throw VacancyNotFoundException()

        val team =
            teamRepository.findById(vacancy.teamId)
                ?: throw TeamNotFoundException()

        interviewPolicy.checkCanView(currentPerson, interview, vacancy, team)
        return assembleDetails(currentPerson, interview)
    }

    private fun assembleDetails(
        currentPerson: Person,
        interview: Interview,
    ): InterviewDetails {
        val candidate =
            personRepository.findById(interview.candidateId)
                ?: throw PersonNotFoundException()
        val teamlead =
            personRepository.findById(interview.teamleadId)
                ?: throw PersonNotFoundException()
        val vacancy =
            vacancyRepository.findById(interview.vacancyId)
                ?: throw VacancyNotFoundException()

        val feedback =
            if (currentPerson.role == PersonRole.CANDIDATE && interview.status != InterviewStatus.COMPLETED) {
                null
            } else {
                interviewFeedbackRepository.findByInterviewId(interview.id)
            }

        val application =
            applicationRepository.findByCandidateIdAndVacancyId(
                candidateId = candidate.id,
                vacancyId = interview.vacancyId,
            )

        return InterviewDetails(
            interview = interview,
            applicationId = application?.id ?: ApplicationId.generate(),
            candidate = candidate,
            teamlead = teamlead,
            vacancy = vacancy,
            feedback = feedback,
        )
    }
}

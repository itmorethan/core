package ru.ifmo.se.api.application.person

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.person.Form
import ru.ifmo.se.api.domain.person.FormId
import ru.ifmo.se.api.domain.person.FormLockedException
import ru.ifmo.se.api.domain.person.FormNotFoundException
import ru.ifmo.se.api.domain.person.FormRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.api.domain.recruitment.ApplicationStatus
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class FormService(
    private val formRepository: FormRepository,
    private val formPolicy: FormPolicy,
    private val applicationRepository: ApplicationRepository,
) {
    @WriteDataAccess
    @Transactional
    fun createForm(
        currentPerson: Person,
        command: CreateFormCommand,
    ): Form {
        val form =
            Form(
                id = FormId.generate(),
                candidateId = currentPerson.id,
                university = command.university,
                motivation = command.motivation,
                petProjects = command.petProjects,
                jobExp = command.jobExp,
                workFormat = command.workFormat,
                skillIds = command.skillIds,
            )
        return formRepository.save(form)
    }

    @ReadOnlyDataAccess
    fun listForms(
        currentPerson: Person,
        pageQuery: PageQuery,
    ): PageResult<Form> {
        formPolicy.checkCanList(currentPerson)
        return formRepository.findAllByCandidateId(currentPerson.id, pageQuery)
    }

    @ReadOnlyDataAccess
    fun getForm(
        currentPerson: Person,
        formId: FormId,
    ): Form {
        val form = formRepository.findById(formId) ?: throw FormNotFoundException()
        formPolicy.checkCanAccess(currentPerson, form)
        return form
    }

    @WriteDataAccess
    @Transactional
    fun updateForm(
        currentPerson: Person,
        formId: FormId,
        command: UpdateFormCommand,
    ): Form {
        val existing = formRepository.findById(formId) ?: throw FormNotFoundException()
        formPolicy.checkCanUpdate(currentPerson, existing)

        val applications = applicationRepository.findAllByFormId(formId)
        val isLocked = applications.any { app -> app.status != ApplicationStatus.NEW }
        if (isLocked) {
            throw FormLockedException()
        }

        val updated =
            existing.copy(
                university = command.university,
                motivation = command.motivation,
                petProjects = command.petProjects,
                jobExp = command.jobExp,
                workFormat = command.workFormat,
                skillIds = command.skillIds,
            )
        return formRepository.save(updated)
    }
}

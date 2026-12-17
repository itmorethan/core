package ru.ifmo.se.api.application.person

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.PageResult
import ru.ifmo.se.api.domain.common.map
import ru.ifmo.se.api.domain.person.Form
import ru.ifmo.se.api.domain.person.FormId
import ru.ifmo.se.api.domain.person.FormInUseException
import ru.ifmo.se.api.domain.person.FormLockedException
import ru.ifmo.se.api.domain.person.FormNotFoundException
import ru.ifmo.se.api.domain.person.FormRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.recruitment.ApplicationRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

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
                name = command.name.normalizedName(),
                university = command.university,
                motivation = command.motivation,
                petProjects = command.petProjects,
                jobExp = command.jobExp,
                workFormat = command.workFormat,
                skillIds = command.skillIds,
                createdAt = Instant.now(),
            )
        return formRepository.save(form)
    }

    @ReadOnlyDataAccess
    fun listForms(
        currentPerson: Person,
        pageQuery: PageQuery,
    ): PageResult<FormOverview> {
        formPolicy.checkCanList(currentPerson)
        val page = formRepository.findActiveByCandidateId(currentPerson.id, pageQuery)
        val formIds = page.items.map { it.id }
        val activeCounts = applicationRepository.countActiveByFormIds(formIds)
        val lockedIds = applicationRepository.findLockedFormIds(formIds)
        return page.map { FormOverview(it, activeCounts[it.id] ?: 0, editable = it.id !in lockedIds) }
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
        val existing = findLiveForm(formId)
        formPolicy.checkCanUpdate(currentPerson, existing)

        val applications = applicationRepository.findAllByFormId(formId)
        val isLocked = applications.any { app -> app.status.locksDocuments }
        if (isLocked) {
            throw FormLockedException()
        }

        val updated =
            existing.copy(
                name = command.name.normalizedName(),
                university = command.university,
                motivation = command.motivation,
                petProjects = command.petProjects,
                jobExp = command.jobExp,
                workFormat = command.workFormat,
                skillIds = command.skillIds,
            )
        return formRepository.save(updated)
    }

    @WriteDataAccess
    @Transactional
    fun deleteForm(
        currentPerson: Person,
        formId: FormId,
    ) {
        val form = findLiveForm(formId)
        formPolicy.checkCanDelete(currentPerson, form)

        val applications = applicationRepository.findAllByFormId(formId)
        when {
            applications.any { it.status.isActive } -> throw FormInUseException()
            applications.isEmpty() -> formRepository.delete(form)
            else -> formRepository.save(form.copy(archivedAt = Instant.now()))
        }
    }

    private fun findLiveForm(formId: FormId): Form =
        formRepository.findById(formId)?.takeUnless { it.isArchived } ?: throw FormNotFoundException()

    private fun String?.normalizedName(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}

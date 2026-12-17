package ru.ifmo.se.api.presentation.person

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.ifmo.se.api.application.person.CreateFormCommand
import ru.ifmo.se.api.application.person.FormService
import ru.ifmo.se.api.application.person.UpdateFormCommand
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.SortDirection
import ru.ifmo.se.api.domain.person.FormId
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.presentation.common.PageResponse
import ru.ifmo.se.api.presentation.common.toPageResponse
import ru.ifmo.se.common.security.RequiresRole
import java.util.UUID

@Validated
@RestController
@RequestMapping("/api/forms")
class FormController(
    private val formService: FormService,
    private val formResponseMapper: FormResponseMapper,
) {
    @GetMapping
    @RequiresRole(PersonRole.CANDIDATE)
    fun listForms(
        @AuthenticationPrincipal currentPerson: Person,
        @Min(0) @RequestParam(defaultValue = "0") page: Int,
        @Min(1) @Max(100) @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<PageResponse<FormListItemResponse>> {
        val pageQuery =
            PageQuery(
                pageNumber = page,
                pageSize = size,
                sortBy = "createdAt",
                sortOrder = SortDirection.DESC,
            )
        val pageResult = formService.listForms(currentPerson, pageQuery)
        return ResponseEntity.ok(pageResult.toPageResponse(size, formResponseMapper::toListItemResponse))
    }

    @PostMapping
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun createForm(
        @AuthenticationPrincipal currentPerson: Person,
        @Valid @RequestBody request: FormRequest,
    ): ResponseEntity<FormResponse> {
        val command =
            CreateFormCommand(
                name = request.name,
                university = request.university,
                motivation = request.motivation,
                petProjects = request.petProjects,
                jobExp = request.jobExp,
                workFormat = request.workFormat,
                skillIds = request.skillIds,
            )
        val created = formService.createForm(currentPerson, command)
        return ResponseEntity.status(HttpStatus.CREATED).body(formResponseMapper.toResponse(created))
    }

    @GetMapping("/{formId}")
    @RequiresRole(
        PersonRole.CANDIDATE,
        PersonRole.ADMIN,
    )
    fun getForm(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable formId: UUID,
    ): ResponseEntity<FormResponse> {
        val form = formService.getForm(currentPerson, FormId(formId))
        return ResponseEntity.ok(formResponseMapper.toResponse(form))
    }

    @PutMapping("/{formId}")
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun updateForm(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable formId: UUID,
        @Valid @RequestBody request: FormRequest,
    ): ResponseEntity<FormResponse> {
        val command =
            UpdateFormCommand(
                name = request.name,
                university = request.university,
                motivation = request.motivation,
                petProjects = request.petProjects,
                jobExp = request.jobExp,
                workFormat = request.workFormat,
                skillIds = request.skillIds,
            )
        val updated = formService.updateForm(currentPerson, FormId(formId), command)
        return ResponseEntity.ok(formResponseMapper.toResponse(updated))
    }

    @DeleteMapping("/{formId}")
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun deleteForm(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable formId: UUID,
    ): ResponseEntity<Void> {
        formService.deleteForm(currentPerson, FormId(formId))
        return ResponseEntity.noContent().build()
    }
}

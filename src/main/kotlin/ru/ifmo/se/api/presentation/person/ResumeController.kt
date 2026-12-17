package ru.ifmo.se.api.presentation.person

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.MediaTypeFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import ru.ifmo.se.api.application.person.ResumeService
import ru.ifmo.se.api.application.person.UploadResumeCommand
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.SortDirection
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.person.ResumeBadRequestException
import ru.ifmo.se.api.domain.person.ResumeId
import ru.ifmo.se.api.presentation.common.PageResponse
import ru.ifmo.se.api.presentation.common.toPageResponse
import ru.ifmo.se.common.security.RequiresRole
import java.util.UUID

@Validated
@RestController
@RequestMapping("/api/resumes")
class ResumeController(
    private val resumeService: ResumeService,
    private val resumeResponseMapper: ResumeResponseMapper,
) {
    @GetMapping
    @RequiresRole(PersonRole.CANDIDATE)
    fun listResumes(
        @AuthenticationPrincipal currentPerson: Person,
        @Min(0) @RequestParam(defaultValue = "0") page: Int,
        @Min(1) @Max(100) @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<PageResponse<ResumeListItemResponse>> {
        val pageQuery =
            PageQuery(
                pageNumber = page,
                pageSize = size,
                sortBy = "createdAt",
                sortOrder = SortDirection.DESC,
            )
        val pageResult = resumeService.listResumes(currentPerson, pageQuery)
        return ResponseEntity.ok(pageResult.toPageResponse(size, resumeResponseMapper::toListItemResponse))
    }

    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun uploadResume(
        @AuthenticationPrincipal currentPerson: Person,
        request: HttpServletRequest,
        @RequestParam("file", required = false) file: MultipartFile?,
    ): ResponseEntity<ResumeResponse> {
        val created = resumeService.uploadResume(currentPerson, extractFile(request, file))
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeResponseMapper.toResponse(created))
    }

    @PutMapping("/{resumeId}", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun updateResume(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable resumeId: UUID,
        request: HttpServletRequest,
        @RequestParam("file", required = false) file: MultipartFile?,
    ): ResponseEntity<ResumeResponse> {
        val updated = resumeService.updateResume(currentPerson, ResumeId(resumeId), extractFile(request, file))
        return ResponseEntity.ok(resumeResponseMapper.toResponse(updated))
    }

    @DeleteMapping("/{resumeId}")
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun deleteResume(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable resumeId: UUID,
    ): ResponseEntity<Void> {
        resumeService.deleteResume(currentPerson, ResumeId(resumeId))
        return ResponseEntity.noContent().build()
    }

    private fun extractFile(
        request: HttpServletRequest,
        file: MultipartFile?,
    ): UploadResumeCommand {
        val part = runCatching { request.getPart("file") }.getOrNull()
        val bytes =
            file?.bytes
                ?: part?.inputStream?.use { it.readAllBytes() }
                ?: request.getParameter("file")?.toByteArray()
                ?: throw ResumeBadRequestException("File part is missing.")

        if (bytes.size > MAX_FILE_SIZE) {
            throw ResumeBadRequestException("File size exceeds 5MB limit.")
        }

        val filename = file?.originalFilename ?: part?.submittedFileName ?: "resume.pdf"
        val contentType =
            file?.contentType
                ?: part?.contentType
                ?: MediaTypeFactory.getMediaType(filename).map { it.toString() }.orElse("application/pdf")

        if (contentType !in ALLOWED_CONTENT_TYPES) {
            throw ResumeBadRequestException(
                "Unsupported resume format: $contentType. Supported: PDF, PNG, JPG, DOCX.",
            )
        }

        return UploadResumeCommand(filename = filename, bytes = bytes)
    }

    @GetMapping("/{resumeId}")
    @RequiresRole(
        PersonRole.CANDIDATE,
        PersonRole.HR,
        PersonRole.TEAM_LEAD,
        PersonRole.MANAGER,
        PersonRole.ADMIN,
    )
    fun getResume(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable resumeId: UUID,
    ): ResponseEntity<ResumeResponse> {
        val resume = resumeService.getResume(currentPerson, ResumeId(resumeId))
        return ResponseEntity.ok(resumeResponseMapper.toResponse(resume))
    }

    @GetMapping("/{resumeId}/content")
    @RequiresRole(
        PersonRole.CANDIDATE,
        PersonRole.HR,
        PersonRole.TEAM_LEAD,
        PersonRole.MANAGER,
        PersonRole.ADMIN,
    )
    fun downloadResume(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable resumeId: UUID,
    ): ResponseEntity<ByteArray> {
        val (resume, bytes) = resumeService.downloadResume(currentPerson, ResumeId(resumeId))
        val mediaType =
            MediaTypeFactory
                .getMediaType(resume.filename)
                .orElse(null) ?: MediaType.APPLICATION_OCTET_STREAM

        return ResponseEntity
            .ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"${resume.filename}\"")
            .contentType(mediaType)
            .body(bytes)
    }

    private companion object {
        private const val MAX_FILE_SIZE = 5 * 1024 * 1024L
        private val ALLOWED_CONTENT_TYPES =
            setOf(
                "application/pdf",
                "image/png",
                "image/jpeg",
                "image/jpg",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            )
    }
}

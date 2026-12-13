package ru.ifmo.se.api.presentation.contest

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.ifmo.se.api.application.contest.ContestAttemptService
import ru.ifmo.se.api.domain.contest.ContestAttemptId
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonId
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.common.security.RequiresRole
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/contests/{contestId}/attempts")
class ContestAttemptController(
    private val contestAttemptService: ContestAttemptService,
    private val contestAttemptResponseMapper: ContestAttemptResponseMapper,
) {
    @GetMapping
    @RequiresRole(
        PersonRole.CANDIDATE,
        PersonRole.HR,
        PersonRole.TEAM_LEAD,
        PersonRole.MANAGER,
        PersonRole.ADMIN,
    )
    fun listContestAttempts(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable contestId: UUID,
        @RequestParam(required = false) personId: UUID?,
    ): ResponseEntity<List<ContestAttemptResponse>> {
        val attempts =
            contestAttemptService.listAttempts(
                caller = currentPerson,
                contestId = ContestId(contestId),
                personId = personId?.let(::PersonId),
            )
        val now = Instant.now()
        return ResponseEntity.ok(attempts.map { contestAttemptResponseMapper.toResponse(it, now) })
    }

    @PostMapping
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun startContestAttempt(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable contestId: UUID,
    ): ResponseEntity<ContestAttemptResponse> {
        val created = contestAttemptService.startAttempt(currentPerson, ContestId(contestId))
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(contestAttemptResponseMapper.toResponse(created))
    }

    @PostMapping("/{attemptId}/finish")
    @RequiresRole(PersonRole.CANDIDATE, PersonRole.ADMIN)
    fun finishContestAttempt(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable contestId: UUID,
        @PathVariable attemptId: UUID,
    ): ResponseEntity<ContestAttemptResponse> {
        val finished =
            contestAttemptService.finishAttempt(
                caller = currentPerson,
                contestId = ContestId(contestId),
                attemptId = ContestAttemptId(attemptId),
            )
        return ResponseEntity.ok(contestAttemptResponseMapper.toResponse(finished))
    }
}

package ru.ifmo.se.api.presentation.submission

import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import ru.ifmo.se.api.application.submission.RunnerServerService
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.submission.RunnerServerId
import ru.ifmo.se.common.security.RequiresRole
import java.util.UUID

@Validated
@RestController
@RequiresRole(PersonRole.ADMIN)
@RequestMapping("/api/runner-servers")
class RunnerServerController(
    private val runnerServerService: RunnerServerService,
    private val runnerServerResponseMapper: RunnerServerResponseMapper,
) {
    @GetMapping
    fun listRunnerServers(
        @AuthenticationPrincipal currentPerson: Person,
    ): ResponseEntity<List<RunnerServerResponse>> =
        ResponseEntity.ok(
            runnerServerService.listRunnerServers(currentPerson).map(runnerServerResponseMapper::toResponse),
        )

    @GetMapping("/{runnerServerId}")
    fun getRunnerServer(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable runnerServerId: UUID,
    ): ResponseEntity<RunnerServerResponse> =
        ResponseEntity.ok(
            runnerServerResponseMapper.toResponse(
                runnerServerService.getRunnerServer(currentPerson, RunnerServerId(runnerServerId)),
            ),
        )

    @DeleteMapping("/{runnerServerId}")
    fun deleteRunnerServer(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable runnerServerId: UUID,
    ): ResponseEntity<Void> {
        runnerServerService.deleteRunnerServer(currentPerson, RunnerServerId(runnerServerId))
        return ResponseEntity.noContent().build()
    }
}

package ru.ifmo.se.api.presentation.submission

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.submission.RunnerServer

@Component
class RunnerServerResponseMapper {
    fun toResponse(domain: RunnerServer): RunnerServerResponse =
        RunnerServerResponse(
            id = domain.id.value,
            ip = domain.ip,
        )
}

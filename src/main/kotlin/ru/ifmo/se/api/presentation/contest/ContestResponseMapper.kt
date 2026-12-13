package ru.ifmo.se.api.presentation.contest

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.Contest

@Component
class ContestResponseMapper {
    fun toResponse(contest: Contest): ContestResponse =
        ContestResponse(
            id = contest.id.value,
            companyId = contest.companyId.value,
            name = contest.name,
            duration = contest.duration,
            maxAttempts = contest.maxAttempts,
        )
}

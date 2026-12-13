package ru.ifmo.se.api.presentation.contest

import org.springframework.stereotype.Component
import ru.ifmo.se.api.domain.contest.ContestAttempt
import java.time.Instant

@Component
class ContestAttemptResponseMapper {
    fun toResponse(
        attempt: ContestAttempt,
        now: Instant = Instant.now(),
    ): ContestAttemptResponse =
        ContestAttemptResponse(
            id = attempt.id.value,
            contestId = attempt.contestId.value,
            personId = attempt.personId.value,
            attemptNumber = attempt.attemptNumber,
            startedAt = attempt.startedAt,
            expiresAt = attempt.expiresAt,
            finishedAt = attempt.finishedAt,
            active = attempt.isActive(now),
        )
}

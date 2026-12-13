package ru.ifmo.se.api.domain.contest

import ru.ifmo.se.api.domain.common.DomainBadRequestException
import ru.ifmo.se.api.domain.common.DomainConflictException
import ru.ifmo.se.api.domain.common.DomainForbiddenException
import ru.ifmo.se.api.domain.common.DomainNotFoundException

class ContestNotFoundException(
    message: String = "Contest not found.",
) : DomainNotFoundException(message)

class ContestBadRequestException(
    message: String = "Bad request.",
) : DomainBadRequestException(message)

class CandidateNotParticipantException(
    message: String = "The candidate does not participate in this contest.",
) : DomainForbiddenException(message)

class ContestAttemptNotFoundException(
    message: String = "Contest attempt not found.",
) : DomainNotFoundException(message)

class ContestActiveAttemptAlreadyExistsException(
    message: String = "An active attempt for this contest already exists.",
) : DomainConflictException(message)

class ContestAttemptsExhaustedException(
    message: String = "Maximum number of participation attempts for this contest has been reached.",
) : DomainConflictException(message)

class NoActiveContestAttemptException(
    message: String = "No active participation attempt for this contest.",
) : DomainConflictException(message)

class ContestAttemptAlreadyFinishedException(
    message: String = "The contest attempt has already finished or expired.",
) : DomainConflictException(message)

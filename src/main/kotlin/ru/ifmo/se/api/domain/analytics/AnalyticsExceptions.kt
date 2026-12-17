package ru.ifmo.se.api.domain.analytics

import ru.ifmo.se.api.domain.common.DomainBadRequestException
import ru.ifmo.se.api.domain.common.DomainNotFoundException

class AnalyticsBadRequestException(
    message: String = "Bad request.",
) : DomainBadRequestException(message)

class AnalyticsNotFoundException(
    message: String = "Resource not found.",
) : DomainNotFoundException(message)

class GitHubActivityUnavailableException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

class GitHubUserNotFoundException(
    username: String,
) : RuntimeException("GitHub user '$username' not found.")
